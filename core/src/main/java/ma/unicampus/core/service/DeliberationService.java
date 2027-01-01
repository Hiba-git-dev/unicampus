package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.ExamenDtos.DecisionModuleResponse;
import ma.unicampus.core.api.dto.ExamenDtos.DeliberationResponse;
import ma.unicampus.core.domain.DecisionDeliberation;
import ma.unicampus.core.domain.Deliberation;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Note;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.domain.SessionExamen;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Stateless
@RolesAllowed({"RESPONSABLE_FILIERE"})
@Interceptors(Audit.class)
public class DeliberationService {

    public static final double NOTE_VALIDATION = 10.0;
    public static final double NOTE_ELIMINATOIRE = 7.0;

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @EJB
    private EvenementMetierPublisher eventPublisher;

    public DeliberationResponse deliberer(Long etudiantId, Long semestreId) {
        return calculer(etudiantId, semestreId, true);
    }

    @RolesAllowed({"ETUDIANT", "SCOLARITE", "RESPONSABLE_FILIERE"})
    public DeliberationResponse consulter(Long etudiantId, Long semestreId) {
        return calculer(etudiantId, semestreId, false);
    }

    private DeliberationResponse calculer(Long etudiantId, Long semestreId, boolean publier) {
        Etudiant etudiant = entityManager.find(Etudiant.class, etudiantId);
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }
        Semestre semestre = entityManager.find(Semestre.class, semestreId);
        if (semestre == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le semestre demandé n’existe pas.");
        }

        List<Note> notes = entityManager.createNamedQuery(Note.FIND_BY_ETUDIANT_AND_SEMESTRE, Note.class)
                .setParameter("etudiantId", etudiantId)
                .setParameter("semestreId", semestreId)
                .getResultList();

        if (notes.isEmpty()) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "Aucune note disponible pour délibérer ce semestre."
            );
        }

        Map<Long, List<Note>> notesParModule = new LinkedHashMap<>();
        for (Note note : notes) {
            notesParModule.computeIfAbsent(note.getModule().getId(), k -> new ArrayList<>()).add(note);
        }

        double sommePonderee = 0.0;
        double sommeCoefficients = 0.0;
        boolean noteEliminatoire = false;
        boolean rattrapagePossible = false;
        List<DecisionModuleResponse> details = new ArrayList<>();

        for (List<Note> notesModule : notesParModule.values()) {
            Module module = notesModule.get(0).getModule();
            double meilleureNote = notesModule.stream().mapToDouble(Note::getValeur).max().orElse(0.0);
            boolean aRattrapage = notesModule.stream().anyMatch(n -> n.getSession() == SessionExamen.RATTRAPAGE);

            sommePonderee += meilleureNote * module.getCoefficient();
            sommeCoefficients += module.getCoefficient();

            if (meilleureNote < NOTE_ELIMINATOIRE) {
                noteEliminatoire = true;
            }
            if (meilleureNote < NOTE_VALIDATION && !aRattrapage) {
                rattrapagePossible = true;
            }

            DecisionDeliberation decisionModule = meilleureNote >= NOTE_VALIDATION
                    ? DecisionDeliberation.ADMIS
                    : (aRattrapage ? DecisionDeliberation.AJOURNE : DecisionDeliberation.RATTRAPAGE);

            details.add(new DecisionModuleResponse(
                    module.getId(), module.getCode(), module.getIntitule(),
                    meilleureNote, module.getCoefficient(), module.getCreditsEcts(), decisionModule
            ));
        }

        double moyenne = Math.round((sommePonderee / sommeCoefficients) * 100.0) / 100.0;
        boolean tousModulesValides = details.stream().allMatch(d -> d.noteRetenue() >= NOTE_VALIDATION);

        DecisionDeliberation decisionSemestre;
        if (tousModulesValides) {
            decisionSemestre = DecisionDeliberation.ADMIS;
        } else if (moyenne >= NOTE_VALIDATION && !noteEliminatoire) {
            decisionSemestre = DecisionDeliberation.ADMIS_COMPENSATION;
        } else if (rattrapagePossible) {
            decisionSemestre = DecisionDeliberation.RATTRAPAGE;
        } else {
            decisionSemestre = DecisionDeliberation.AJOURNE;
        }

        List<DecisionModuleResponse> detailsAjustes = details.stream()
                .map(d -> {
                    if (decisionSemestre == DecisionDeliberation.ADMIS_COMPENSATION
                            && d.noteRetenue() < NOTE_VALIDATION) {
                        return new DecisionModuleResponse(
                                d.moduleId(), d.moduleCode(), d.intitule(),
                                d.noteRetenue(), d.coefficient(), d.creditsEcts(),
                                DecisionDeliberation.ADMIS_COMPENSATION
                        );
                    }
                    return d;
                })
                .toList();

        if (!publier) {
            if (notes.stream().anyMatch(n -> !n.isValidee())) throw new ma.unicampus.core.security.Refus();
            Deliberation resultat = entityManager.createQuery("""
                    select d from Deliberation d where d.etudiant.id = :etudiant and d.semestre.id = :semestre
                    order by d.dateDeliberation desc
                    """, Deliberation.class).setParameter("etudiant", etudiantId).setParameter("semestre", semestreId)
                    .setMaxResults(1).getResultStream().findFirst()
                    .orElseThrow(() -> new MetierException(MetierException.ErrorCode.NOT_FOUND, "Relevé non publié."));
            return new DeliberationResponse(resultat.getId(), etudiantId, semestreId, semestre.getCode(),
                    resultat.getMoyenneGenerale(), resultat.getDecision(), detailsAjustes, resultat.getDateDeliberation());
        }
        notes.forEach(n -> n.setValidee(true));

        Instant maintenant = Instant.now();
        Deliberation deliberation = new Deliberation(etudiant, semestre, moyenne, decisionSemestre, maintenant);
        entityManager.persist(deliberation);
        entityManager.flush();

        if (eventPublisher != null) {
            eventPublisher.publier(
                    "NOTES_PUBLIEES",
                    "{\"etudiantId\":" + etudiantId
                            + ",\"semestreId\":" + semestreId
                            + ",\"moyenne\":" + moyenne
                            + ",\"decision\":\"" + decisionSemestre + "\"}"
            );
        }

        return new DeliberationResponse(
                deliberation.getId(), etudiantId, semestreId, semestre.getCode(),
                moyenne, decisionSemestre, detailsAjustes, maintenant
        );
    }
}
