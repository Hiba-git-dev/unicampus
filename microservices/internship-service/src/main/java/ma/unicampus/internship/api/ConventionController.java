package ma.unicampus.internship.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ma.unicampus.commun.PageResponse;
import ma.unicampus.commun.securite.Utilisateur;
import ma.unicampus.internship.domain.StatutConvention;
import ma.unicampus.internship.service.ConventionService;
import ma.unicampus.internship.service.DemandeService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * L'entreprise n'a pas de compte sur la plateforme : la scolarité enregistre
 * sa signature et l'encadrant saisit sa note.
 */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Stages", description = "Conventions, cycle de vie et évaluation (F-19 à F-21)")
public class ConventionController {

    private static final String SCOLARITE = "SCOLARITE";

    private final ConventionService conventions;
    private final DemandeService demandes;

    public ConventionController(ConventionService conventions, DemandeService demandes) {
        this.conventions = conventions;
        this.demandes = demandes;
    }

    @PostMapping("/conventions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Déposer une demande, traitée en asynchrone (ETUDIANT)")
    public DemandeRecue deposer(@Valid @RequestBody DemandeRequest demande, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(demande.etudiantId());
        return new DemandeRecue(demandes.deposer(demande));
    }

    @GetMapping("/conventions")
    @Operation(summary = "Toutes les conventions (SCOLARITE, RESPONSABLE_FILIERE)")
    public PageResponse<ConventionResponse> lister(
            @RequestParam(required = false) StatutConvention statut,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return conventions.lister(statut, page, size);
    }

    @GetMapping("/conventions/encadrees")
    @Operation(summary = "Stages que j'encadre (ENSEIGNANT)")
    public List<ConventionResponse> encadrees(JwtAuthenticationToken jeton) {
        return conventions.parEncadrant(String.valueOf(Utilisateur.de(jeton).email()));
    }

    @GetMapping("/etudiants/{etudiantId}/conventions")
    @Operation(summary = "Conventions d'un étudiant")
    public List<ConventionResponse> parEtudiant(@PathVariable Long etudiantId, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(etudiantId, SCOLARITE, "RESPONSABLE_FILIERE");
        return conventions.parEtudiant(etudiantId);
    }

    @GetMapping("/conventions/{id}")
    @Operation(summary = "Consulter une convention")
    public ConventionResponse trouver(@PathVariable Long id, JwtAuthenticationToken jeton) {
        ConventionResponse convention = conventions.trouver(id);
        Utilisateur utilisateur = Utilisateur.de(jeton);
        if (!estEncadrant(utilisateur, convention)) {
            utilisateur.exigerEtudiantOuRole(convention.etudiantId(), SCOLARITE, "RESPONSABLE_FILIERE");
        }
        return convention;
    }

    @PutMapping("/conventions/{id}/validation")
    @Operation(summary = "Valider la demande (encadrant désigné)")
    public ConventionResponse valider(@PathVariable Long id, JwtAuthenticationToken jeton) {
        exigerEncadrant(id, jeton);
        return conventions.valider(id);
    }

    @PutMapping("/conventions/{id}/signature")
    @Operation(summary = "Enregistrer la signature de l'entreprise (SCOLARITE)")
    public ConventionResponse signer(@PathVariable Long id, @Valid @RequestBody SignatureRequest requete) {
        return conventions.signer(id, requete.signataire());
    }

    @PutMapping("/conventions/{id}/demarrage")
    @Operation(summary = "Démarrer le stage (SCOLARITE)")
    public ConventionResponse demarrer(@PathVariable Long id) {
        return conventions.demarrer(id);
    }

    @PostMapping("/conventions/{id}/evaluations")
    @Operation(summary = "Saisir la note de l'entreprise ou de l'encadrant (encadrant désigné)")
    public ConventionResponse evaluer(@PathVariable Long id, @Valid @RequestBody EvaluationRequest requete,
                                      JwtAuthenticationToken jeton) {
        exigerEncadrant(id, jeton);
        return conventions.evaluer(id, requete);
    }

    @PutMapping("/conventions/{id}/interruption")
    @Operation(summary = "Déclarer le stage interrompu (encadrant désigné ou SCOLARITE)")
    public ConventionResponse interrompre(@PathVariable Long id, @Valid @RequestBody InterruptionRequest requete,
                                          JwtAuthenticationToken jeton) {
        if (!Utilisateur.de(jeton).aRole(SCOLARITE)) {
            exigerEncadrant(id, jeton);
        }
        return conventions.interrompre(id, requete.motif());
    }

    private void exigerEncadrant(Long id, JwtAuthenticationToken jeton) {
        Utilisateur utilisateur = Utilisateur.de(jeton);
        if (!estEncadrant(utilisateur, conventions.trouver(id))) {
            throw utilisateur.refuser("convention " + id);
        }
    }

    private static boolean estEncadrant(Utilisateur utilisateur, ConventionResponse convention) {
        return utilisateur.aRole("ENSEIGNANT") && convention.encadrantEmail().equalsIgnoreCase(utilisateur.email());
    }
}
