package ma.unicampus.library.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Règle RM-04, calculée à partir des prêts non régularisés d'un étudiant :
 * plus de 7 jours de retard suspend l'emprunt et coûte 5 MAD par jour ;
 * plus de 3 retards dans une même année bloque le compte.
 */
public record CompteLecteur(boolean suspendu, boolean bloque, BigDecimal penalitesDues, int retardsNonRegularises) {

    public static final int JOURS_TOLERES = 7;
    public static final int RETARDS_TOLERES = 3;
    public static final BigDecimal PENALITE_PAR_JOUR = BigDecimal.valueOf(5);

    public static CompteLecteur calculer(List<Pret> nonRegularises, LocalDate aujourdhui) {
        List<Pret> retards = nonRegularises.stream().filter(p -> p.joursRetard(aujourdhui) > 0).toList();
        BigDecimal dues = retards.stream()
                .map(p -> penalite(p.joursRetard(aujourdhui)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean suspendu = retards.stream().anyMatch(p -> p.joursRetard(aujourdhui) > JOURS_TOLERES);
        boolean bloque = retards.stream()
                .collect(Collectors.groupingBy(p -> p.getDateEcheance().getYear(), Collectors.counting()))
                .values().stream().anyMatch(nombre -> nombre > RETARDS_TOLERES);
        return new CompteLecteur(suspendu, bloque, dues, retards.size());
    }

    /** Dès que les 7 jours sont dépassés, tous les jours de retard comptent. */
    public static BigDecimal penalite(long joursRetard) {
        return joursRetard > JOURS_TOLERES
                ? PENALITE_PAR_JOUR.multiply(BigDecimal.valueOf(joursRetard))
                : BigDecimal.ZERO;
    }

    public boolean peutEmprunter() {
        return !suspendu && !bloque;
    }
}
