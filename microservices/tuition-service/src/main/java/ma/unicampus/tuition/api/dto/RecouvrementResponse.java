package ma.unicampus.tuition.api.dto;

import java.math.BigDecimal;

/** Indicateur "recouvrement des frais" du tableau de bord (F-30) ; taux en pourcentage. */
public record RecouvrementResponse(BigDecimal facture, BigDecimal encaisse, BigDecimal reste, BigDecimal taux) {
}
