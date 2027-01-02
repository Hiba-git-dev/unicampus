package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.ExamenDtos.NoteRequest;
import ma.unicampus.core.api.dto.ExamenDtos.NoteResponse;
import ma.unicampus.core.domain.Absence;
import ma.unicampus.core.domain.DelegationNote;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.InscriptionPedagogique;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Note;
import ma.unicampus.core.domain.Seance;
import ma.unicampus.core.domain.SessionExamen;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Stateless
@RolesAllowed({"ENSEIGNANT"})
@Interceptors(Audit.class)
public class NoteService {

    public static final double SEUIL_EXCLUSION_ABSENCES = 0.25;

    @jakarta.inject.Inject ma.unicampus.core.security.Identite identite;
    @jakarta.inject.Inject ma.unicampus.core.security.Acces acces;

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @jakarta.inject.Inject
    private java.time.Clock horloge = java.time.Clock.systemUTC();

    public NoteResponse saisir(NoteRequest request) {
        return saisir(request, LocalDate.now(horloge));
    }

    NoteResponse saisir(NoteRequest request, LocalDate dateJour) {
        if (request.valeur() < 0.0 || request.valeur() > 20.0) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "La note doit être comprise entre 0 et 20."
            );
        }

        Etudiant etudiant = entityManager.find(Etudiant.class, request.etudiantId());
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }
        Module module = entityManager.find(Module.class, request.moduleId());
        if (module == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le module demandé n’existe pas.");
        }

        Enseignant saisiePar = null;
        if (request.enseignantId() != null) {
            saisiePar = entityManager.find(Enseignant.class, request.enseignantId());
            if (saisiePar == null) {
                throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’enseignant demandé n’existe pas.");
            }
            verifierAutorisationSaisie(module, saisiePar, dateJour);
        }

        verifierPrerequis(etudiant, module);

        if (request.session() == SessionExamen.NORMALE) {
            verifierTauxAbsences(etudiant, module);
        }

        List<Note> existantes = entityManager.createNamedQuery(Note.FIND_BY_ETUDIANT_AND_MODULE, Note.class)
                .setParameter("etudiantId", etudiant.getId())
                .setParameter("moduleId", module.getId())
                .getResultList();

        Note note = existantes.stream()
                .filter(n -> n.getSession() == request.session())
                .findFirst()
                .orElse(null);

        if (note == null) {
            note = new Note(etudiant, module, request.session(), request.valeur(), saisiePar);
            entityManager.persist(note);
        } else {
            if (note.isValidee()) {
                throw new MetierException(MetierException.ErrorCode.CONFLICT, "Note déjà délibérée.");
            }
            note.setValeur(request.valeur());
            note.setSaisiePar(saisiePar);
        }
        entityManager.flush();
        return versResponse(note);
    }

    @RolesAllowed({"RESPONSABLE_FILIERE", "ETUDIANT", "ENSEIGNANT"})
    public List<NoteResponse> listerParEtudiantEtSemestre(Long etudiantId, Long semestreId) {
        return entityManager.createNamedQuery(Note.FIND_BY_ETUDIANT_AND_SEMESTRE, Note.class)
                .setParameter("etudiantId", etudiantId)
                .setParameter("semestreId", semestreId)
                .getResultList()
                .stream()
                .filter(n -> !identite.est("ETUDIANT") || n.isValidee())
                .filter(n -> identite.est("ETUDIANT") || acces.module(n.getModule().getId()))
                .map(this::versResponse)
                .toList();
    }

    private void verifierAutorisationSaisie(Module module, Enseignant enseignant, LocalDate dateJour) {
        if (module.getResponsable() != null && module.getResponsable().getId().equals(enseignant.getId())) {
            return;
        }
        long delegations = entityManager.createNamedQuery(DelegationNote.COUNT_ACTIVE, Long.class)
                .setParameter("moduleId", module.getId())
                .setParameter("delegueId", enseignant.getId())
                .setParameter("dateJour", dateJour)
                .getSingleResult();
        if (delegations == 0) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Cet enseignant n’est ni responsable du module ni titulaire d’une délégation active."
            );
        }
    }

    private void verifierPrerequis(Etudiant etudiant, Module module) {
        Set<Module> prerequis = module.getPrerequis();
        if (prerequis == null || prerequis.isEmpty()) {
            return;
        }
        Set<Long> valides = new HashSet<>(entityManager
                .createNamedQuery(InscriptionPedagogique.FIND_VALIDES_MODULE_IDS, Long.class)
                .setParameter("etudiantId", etudiant.getId())
                .getResultList());

        boolean tousValides = prerequis.stream().allMatch(p -> valides.contains(p.getId()));
        if (!tousValides) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Saisie bloquée : les prérequis du module ne sont pas validés (RM-02)."
            );
        }
    }

    private void verifierTauxAbsences(Etudiant etudiant, Module module) {
        long totalSeances = entityManager.createNamedQuery(Seance.COUNT_BY_MODULE, Long.class)
                .setParameter("moduleId", module.getId())
                .getSingleResult();
        if (totalSeances == 0) {
            return;
        }
        long absencesNonJustifiees = entityManager
                .createNamedQuery(Absence.COUNT_BY_ETUDIANT_AND_MODULE, Long.class)
                .setParameter("etudiantId", etudiant.getId())
                .setParameter("moduleId", module.getId())
                .getSingleResult();

        double taux = (double) absencesNonJustifiees / totalSeances;
        if (taux > SEUIL_EXCLUSION_ABSENCES) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Étudiant exclu de la session normale : taux d’absences supérieur à 25 % (RM-06)."
            );
        }
    }

    private NoteResponse versResponse(Note n) {
        return new NoteResponse(
                n.getId(),
                n.getEtudiant().getId(),
                n.getModule().getId(),
                n.getModule().getCode(),
                n.getSession(),
                n.getValeur(),
                n.isValidee(),
                n.getDateSaisie()
        );
    }
}
