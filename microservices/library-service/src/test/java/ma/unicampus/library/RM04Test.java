package ma.unicampus.library;

import ma.unicampus.library.domain.CompteLecteur;
import ma.unicampus.library.domain.Pret;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** RM-04 : suspension, pénalité et blocage. La réservation est testée dans PretIT. */
class RM04Test {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 11, 20);

    @Test
    void septJoursDeRetardNeSuspendentPas() {
        CompteLecteur compte = compte(retard(7));

        assertThat(compte.peutEmprunter()).isTrue();
        assertThat(compte.penalitesDues()).isEqualByComparingTo("0");
    }

    @Test
    void huitJoursDeRetardSuspendentEtCoutentCinqMadParJour() {
        CompteLecteur compte = compte(retard(8));

        assertThat(compte.suspendu()).isTrue();
        assertThat(compte.penalitesDues()).isEqualByComparingTo("40");
    }

    @Test
    void laPenaliteSArreteAuRetourMaisLaSuspensionResteJusquALaRegularisation() {
        Pret rendu = retard(30);
        rendu.retourner(rendu.getDateEcheance().plusDays(10));

        assertThat(compte(rendu).penalitesDues()).isEqualByComparingTo("50");
        assertThat(compte(rendu).peutEmprunter()).isFalse();
    }

    @Test
    void leCompteEstBloqueAuDelaDeTroisRetardsDansLAnnee() {
        assertThat(compte(retards(3)).bloque()).isFalse();
        assertThat(compte(retards(4)).bloque()).isTrue();
    }

    @Test
    void lesRetardsDAnneesDifferentesNeSAdditionnentPas() {
        Pret ancien = new Pret(null, 1L, LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 15));
        ancien.retourner(LocalDate.of(2025, 11, 17));
        Pret[] tous = IntStream.rangeClosed(0, 3).mapToObj(i -> i == 0 ? ancien : retard(1)).toArray(Pret[]::new);

        assertThat(compte(tous).bloque()).isFalse();
    }

    private static Pret retard(int jours) {
        LocalDate echeance = AUJOURDHUI.minusDays(jours);
        return new Pret(null, 1L, echeance.minusDays(14), echeance);
    }

    private static Pret[] retards(int nombre) {
        return IntStream.range(0, nombre).mapToObj(i -> retard(1)).toArray(Pret[]::new);
    }

    private static CompteLecteur compte(Pret... prets) {
        return CompteLecteur.calculer(List.of(prets), AUJOURDHUI);
    }
}
