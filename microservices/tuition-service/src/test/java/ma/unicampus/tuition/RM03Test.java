package ma.unicampus.tuition;

import ma.unicampus.tuition.domain.Bareme;
import ma.unicampus.tuition.domain.Facture;
import ma.unicampus.tuition.domain.StatutFacture;
import ma.unicampus.tuition.ministere.StatutBourse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** RM-03 : réduction et plafond. La panne du Ministère est testée dans FactureIT. */
class RM03Test {

    private static final Bareme BAREME = new Bareme(new BigDecimal("40000"), Map.of("GI", new BigDecimal("50000")),
            Map.of(StatutBourse.TOTALE, new BigDecimal("100"), StatutBourse.PARTIELLE, new BigDecimal("50")),
            new BigDecimal("30000"), 3, 2);

    @Test
    void laReductionDependDuStatutDeBourse() {
        assertThat(BAREME.reduction(new BigDecimal("20000"), StatutBourse.TOTALE)).isEqualByComparingTo("20000");
        assertThat(BAREME.reduction(new BigDecimal("20000"), StatutBourse.PARTIELLE)).isEqualByComparingTo("10000");
        assertThat(BAREME.reduction(new BigDecimal("20000"), StatutBourse.AUCUNE)).isEqualByComparingTo("0");
    }

    @Test
    void laReductionNeDepassePasLePlafondAnnuel() {
        assertThat(BAREME.reduction(BAREME.tarif("GI"), StatutBourse.TOTALE)).isEqualByComparingTo("30000");
    }

    @Test
    void lEcheancierEstEgalAuNetMalgreLArrondi() {
        Facture facture = new Facture(1L, "R1", "X", "ENSAM", 2026, new BigDecimal("10000"), LocalDate.of(2026, 9, 1));
        facture.emettre(BigDecimal.ZERO, LocalDate.of(2026, 10, 1), 3, 2);

        assertThat(facture.getStatut()).isEqualTo(StatutFacture.EMISE);
        assertThat(facture.getEcheances()).extracting(e -> e.getMontant().toPlainString())
                .containsExactly("3333.33", "3333.33", "3333.34");
        assertThat(facture.getEcheances().get(2).getDate()).isEqualTo(LocalDate.of(2027, 2, 1));
    }

    @Test
    void uneFactureEntierementCouverteEstPayee() {
        Facture facture = new Facture(1L, "R1", "X", "ENSAM", 2026, new BigDecimal("10000"), LocalDate.of(2026, 9, 1));
        facture.emettre(new BigDecimal("10000"), LocalDate.of(2026, 10, 1), 3, 2);

        assertThat(facture.getStatut()).isEqualTo(StatutFacture.PAYEE);
    }
}
