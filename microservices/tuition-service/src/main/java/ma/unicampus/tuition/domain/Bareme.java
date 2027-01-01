package ma.unicampus.tuition.domain;

import ma.unicampus.tuition.ministere.StatutBourse;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

/** Tarifs et réductions (RM-03), lus dans application.yml sous "unicampus.frais". */
@ConfigurationProperties("unicampus.frais")
public record Bareme(BigDecimal tarifDefaut, Map<String, BigDecimal> tarifs,
                     Map<StatutBourse, BigDecimal> pourcentages, BigDecimal plafondAnnuel,
                     int nombreEcheances, int moisEntreEcheances) {

    public Bareme {
        tarifs = tarifs == null ? Map.of() : tarifs;
        pourcentages = pourcentages == null ? Map.of() : pourcentages;
    }

    public BigDecimal tarif(String filiereCode) {
        return tarifs.getOrDefault(filiereCode, tarifDefaut);
    }

    /** Une facture par étudiant et par an : le plafond de la facture est donc le plafond annuel. */
    public BigDecimal reduction(BigDecimal montant, StatutBourse statut) {
        return montant.multiply(pourcentages.getOrDefault(statut, BigDecimal.ZERO))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
                .min(plafondAnnuel);
    }
}
