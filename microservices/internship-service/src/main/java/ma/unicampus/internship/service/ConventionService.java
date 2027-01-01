package ma.unicampus.internship.service;

import ma.unicampus.commun.PageResponse;
import ma.unicampus.commun.erreurs.IntrouvableException;
import ma.unicampus.commun.evenements.EvenementPublisher;
import ma.unicampus.internship.api.ConventionResponse;
import ma.unicampus.internship.api.DemandeRequest;
import ma.unicampus.internship.api.EvaluationRequest;
import ma.unicampus.internship.domain.Convention;
import ma.unicampus.internship.domain.ConventionRepository;
import ma.unicampus.internship.domain.StatutConvention;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Cycle de vie et évaluation des stages (F-20, F-21, RM-05). */
@Service
@Transactional
public class ConventionService {

    private final ConventionRepository conventions;
    private final EvenementPublisher evenements;
    private final Responsables responsables;
    private final Clock horloge;

    public ConventionService(ConventionRepository conventions, EvenementPublisher evenements,
                             Responsables responsables, Clock horloge) {
        this.conventions = conventions;
        this.evenements = evenements;
        this.responsables = responsables;
        this.horloge = horloge;
    }

    /** Le broker peut livrer deux fois le même message : la référence évite le doublon. */
    public void enregistrer(String reference, DemandeRequest d) {
        if (conventions.existsByReference(reference)) {
            return;
        }
        prevenirEtudiant(conventions.save(new Convention(reference, d.etudiantId(), d.filiereCode(), d.entreprise(),
                d.sujet(), d.encadrantEmail(), d.dateDebut(), d.dateFin())));
    }

    public ConventionResponse valider(Long id) {
        return avancer(id, Convention::valider);
    }

    public ConventionResponse signer(Long id, String signataire) {
        return avancer(id, c -> c.signer(signataire));
    }

    public ConventionResponse demarrer(Long id) {
        return avancer(id, c -> c.demarrer(LocalDate.now(horloge)));
    }

    public ConventionResponse evaluer(Long id, EvaluationRequest r) {
        return avancer(id, c -> {
            if (c.evaluer(r.source(), r.note())) {
                alerterResponsable(c, "évaluation " + r.source() + " de " + r.note().toPlainString() + "/20");
            }
        });
    }

    public ConventionResponse interrompre(Long id, String motif) {
        return avancer(id, c -> {
            c.interrompre(motif);
            alerterResponsable(c, "stage interrompu (" + motif + ")");
        });
    }

    @Transactional(readOnly = true)
    public ConventionResponse trouver(Long id) {
        return ConventionResponse.de(convention(id));
    }

    @Transactional(readOnly = true)
    public List<ConventionResponse> parEtudiant(Long etudiantId) {
        return conventions.findByEtudiantIdOrderByIdDesc(etudiantId).stream().map(ConventionResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ConventionResponse> parEncadrant(String email) {
        return conventions.findByEncadrantEmailIgnoreCaseOrderByIdDesc(email).stream()
                .map(ConventionResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ConventionResponse> lister(StatutConvention statut, int page, int size) {
        PageRequest pagination = PageRequest.of(page, size, Sort.by("id").descending());
        return PageResponse.de((statut == null ? conventions.findAll(pagination)
                : conventions.findByStatut(statut, pagination)).map(ConventionResponse::de));
    }

    private ConventionResponse avancer(Long id, Consumer<Convention> etape) {
        Convention convention = convention(id);
        StatutConvention avant = convention.getStatut();
        etape.accept(convention);
        if (convention.getStatut() != avant) {
            prevenirEtudiant(convention);
        }
        return ConventionResponse.de(convention);
    }

    private void prevenirEtudiant(Convention c) {
        evenements.publier("STAGE_STATUT", Map.of("conventionId", c.getId(), "etudiantId", c.getEtudiantId(),
                "entreprise", c.getEntreprise(), "statut", c.getStatut()));
    }

    /** RM-05 : envoyé sur le topic en 2 secondes environ, puis email et temps réel. */
    private void alerterResponsable(Convention c, String motif) {
        evenements.publier("STAGE_A_RISQUE", Map.of("conventionId", c.getId(),
                "destinataire", responsables.email(c.getFiliereCode()), "stagiaireId", c.getEtudiantId(),
                "entreprise", c.getEntreprise(), "motif", motif));
    }

    private Convention convention(Long id) {
        return conventions.findById(id)
                .orElseThrow(() -> new IntrouvableException("La convention demandée n'existe pas."));
    }
}
