package ma.unicampus.library.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ma.unicampus.commun.securite.Utilisateur;
import ma.unicampus.library.api.dto.OuvrageEmprunte;
import ma.unicampus.library.api.dto.PretRequest;
import ma.unicampus.library.api.dto.PretResponse;
import ma.unicampus.library.api.dto.ReservationRequest;
import ma.unicampus.library.api.dto.ReservationResponse;
import ma.unicampus.library.domain.CompteLecteur;
import ma.unicampus.library.service.PretService;
import ma.unicampus.library.service.ReservationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Un étudiant n'accède qu'à ses propres prêts et réservations (S-07). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Prêts", description = "Prêts, réservations, pénalités et historique (F-16 à F-18)")
public class PretController {

    private static final String BIBLIOTHECAIRE = "BIBLIOTHECAIRE";

    private final PretService prets;
    private final ReservationService reservations;

    public PretController(PretService prets, ReservationService reservations) {
        this.prets = prets;
        this.reservations = reservations;
    }

    @PostMapping("/prets")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Prêter un exemplaire à un étudiant (BIBLIOTHECAIRE)")
    public PretResponse emprunter(@Valid @RequestBody PretRequest requete) {
        return prets.emprunter(requete);
    }

    @PutMapping("/prets/{id}/retour")
    @Operation(summary = "Enregistrer le retour d'un livre (BIBLIOTHECAIRE)")
    public PretResponse retourner(@PathVariable Long id) {
        return prets.retourner(id);
    }

    @GetMapping("/ouvrages/{id}/prets")
    @Operation(summary = "Historique des prêts d'un ouvrage (BIBLIOTHECAIRE)")
    public List<PretResponse> historiqueOuvrage(@PathVariable Long id) {
        return prets.historiqueOuvrage(id);
    }

    @GetMapping("/etudiants/{etudiantId}/prets")
    @Operation(summary = "Historique des prêts d'un étudiant")
    public List<PretResponse> historiqueEtudiant(@PathVariable Long etudiantId, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(etudiantId, BIBLIOTHECAIRE);
        return prets.historiqueEtudiant(etudiantId);
    }

    @GetMapping("/etudiants/{etudiantId}/compte")
    @Operation(summary = "Suspension, blocage et pénalités d'un étudiant (RM-04)")
    public CompteLecteur compte(@PathVariable Long etudiantId, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(etudiantId, BIBLIOTHECAIRE);
        return prets.compte(etudiantId);
    }

    @PutMapping("/etudiants/{etudiantId}/regularisation")
    @Operation(summary = "Régulariser les retards après paiement (BIBLIOTHECAIRE)")
    public CompteLecteur regulariser(@PathVariable Long etudiantId) {
        return prets.regulariser(etudiantId);
    }

    @PostMapping("/reservations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Réserver un ouvrage indisponible")
    public ReservationResponse reserver(@Valid @RequestBody ReservationRequest requete, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(requete.etudiantId(), BIBLIOTHECAIRE);
        return reservations.reserver(requete);
    }

    @GetMapping("/etudiants/{etudiantId}/reservations")
    @Operation(summary = "Réservations d'un étudiant")
    public List<ReservationResponse> reservations(@PathVariable Long etudiantId, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(etudiantId, BIBLIOTHECAIRE);
        return reservations.listerParEtudiant(etudiantId);
    }

    @DeleteMapping("/reservations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler une réservation")
    public void annuler(@PathVariable Long id, JwtAuthenticationToken jeton) {
        Utilisateur.de(jeton).exigerEtudiantOuRole(reservations.etudiantDe(id), BIBLIOTHECAIRE);
        reservations.annuler(id);
    }

    @GetMapping("/statistiques/ouvrages-plus-empruntes")
    @Operation(summary = "Ouvrages les plus empruntés, pour le tableau de bord (F-30)")
    public List<OuvrageEmprunte> plusEmpruntes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin,
            @RequestParam(defaultValue = "") String etablissement,
            @RequestParam(defaultValue = "10") @Min(1) @Max(50) int limite) {
        return prets.plusEmpruntes(debut, fin, etablissement, limite);
    }
}
