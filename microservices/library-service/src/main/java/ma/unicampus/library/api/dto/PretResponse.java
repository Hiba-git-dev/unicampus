package ma.unicampus.library.api.dto;

import ma.unicampus.library.domain.CompteLecteur;
import ma.unicampus.library.domain.Pret;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PretResponse(Long id, Long etudiantId, Long exemplaireId, String titre, LocalDate dateEmprunt,
                           LocalDate dateEcheance, LocalDate dateRetour, long joursRetard, BigDecimal penalite,
                           boolean regularise) {

    public static PretResponse de(Pret p, LocalDate aujourdhui) {
        long retard = p.joursRetard(aujourdhui);
        return new PretResponse(p.getId(), p.getEtudiantId(), p.getExemplaire().getId(),
                p.getExemplaire().getOuvrage().getTitre(), p.getDateEmprunt(), p.getDateEcheance(),
                p.getDateRetour(), retard, CompteLecteur.penalite(retard), p.isRegularise());
    }
}
