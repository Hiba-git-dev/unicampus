package ma.unicampus.tuition.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ImpayeResponse(Long factureId, String numero, Long etudiantId, int rang, LocalDate dateEcheance,
                             BigDecimal reste) {
}
