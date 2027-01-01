package ma.unicampus.tuition.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ma.unicampus.commun.PageResponse;
import ma.unicampus.commun.securite.Utilisateur;
import ma.unicampus.tuition.api.dto.FactureRequest;
import ma.unicampus.tuition.api.dto.FactureResponse;
import ma.unicampus.tuition.api.dto.ImpayeResponse;
import ma.unicampus.tuition.api.dto.PaiementRequest;
import ma.unicampus.tuition.api.dto.RecouvrementResponse;
import ma.unicampus.tuition.domain.ModePaiement;
import ma.unicampus.tuition.domain.StatutFacture;
import ma.unicampus.tuition.service.FacturationService;
import ma.unicampus.tuition.service.FactureService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Un étudiant n'accède qu'à ses propres factures (S-07). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Frais", description = "Factures, bourses, paiements et impayés (F-22 à F-24)")
public class FactureController {

    private static final String COMPTABLE = "COMPTABLE";

    private final FactureService factures;
    private final FacturationService facturation;

    public FactureController(FactureService factures, FacturationService facturation) {
        this.factures = factures;
        this.facturation = facturation;
    }

    @PostMapping("/factures")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Facturer un étudiant (COMPTABLE). Normalement automatique à l'inscription.")
    public FactureResponse facturer(@Valid @RequestBody FactureRequest requete) {
        return facturation.facturer(requete);
    }

    @GetMapping("/factures")
    @Operation(summary = "Lister les factures (COMPTABLE)")
    public PageResponse<FactureResponse> lister(
            @RequestParam(required = false) StatutFacture statut,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return factures.lister(statut, page, size);
    }

    @GetMapping("/factures/impayes")
    @Operation(summary = "Échéances dépassées et non payées (COMPTABLE)")
    public List<ImpayeResponse> impayes() {
        return factures.impayes();
    }

    @GetMapping("/factures/{id}")
    @Operation(summary = "Consulter une facture, son échéancier et ses paiements")
    public FactureResponse trouver(@PathVariable Long id, JwtAuthenticationToken jeton) {
        return autorisee(id, jeton);
    }

    @GetMapping("/factures/{id}/pdf")
    @Operation(summary = "Télécharger la facture en PDF")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, JwtAuthenticationToken jeton) {
        FactureResponse facture = autorisee(id, jeton);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + facture.numero() + ".pdf\"")
                .body(factures.pdf(id));
    }

    @PostMapping("/factures/{id}/paiements")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Payer. ETUDIANT : carte simulée seulement ; COMPTABLE : tous les modes")
    public FactureResponse payer(@PathVariable Long id, @Valid @RequestBody PaiementRequest requete,
                                 JwtAuthenticationToken jeton) {
        autorisee(id, jeton);
        Utilisateur utilisateur = Utilisateur.de(jeton);
        // Un étudiant ne peut pas déclarer lui-même avoir payé en espèces.
        if (!utilisateur.aRole(COMPTABLE) && requete.mode() != ModePaiement.CARTE) {
            throw utilisateur.refuser("paiement " + requete.mode() + " sur la facture " + id);
        }
        return factures.payer(id, requete);
    }

    @GetMapping("/etudiants/{etudiantId}/factures")
    @Operation(summary = "Factures d'un étudiant")
    public List<FactureResponse> parEtudiant(@PathVariable Long etudiantId, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(etudiantId, COMPTABLE);
        return factures.listerParEtudiant(etudiantId);
    }

    @GetMapping("/statistiques/recouvrement")
    @Operation(summary = "Taux de recouvrement, pour le tableau de bord (F-30)")
    public RecouvrementResponse recouvrement(
            @RequestParam(required = false) Integer annee,
            @RequestParam(defaultValue = "") String filiere,
            @RequestParam(defaultValue = "") String etablissement,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        return factures.recouvrement(annee, filiere, etablissement, debut, fin);
    }

    private FactureResponse autorisee(Long id, JwtAuthenticationToken jeton) {
        FactureResponse facture = factures.trouver(id);
        Utilisateur.de(jeton).exigerEtudiantOuRole(facture.etudiantId(), COMPTABLE);
        return facture;
    }
}
