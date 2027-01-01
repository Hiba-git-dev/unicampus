package ma.unicampus.tuition.api.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ma.unicampus.tuition.domain.ModePaiement;

import java.math.BigDecimal;

/** jetonCarte : jeton fictif de la carte simulée. Aucun numéro de carte n'est accepté ni stocké. */
public record PaiementRequest(
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal montant,
        @NotNull ModePaiement mode,
        @Size(max = 50) String jetonCarte) {
}
