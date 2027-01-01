package ma.unicampus.internship;

import jakarta.jms.JMSConsumer;
import jakarta.jms.JMSContext;
import jakarta.jms.Message;
import ma.unicampus.commun.evenements.EvenementRelais;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** RM-05 : l'alerte part sur le topic JMS, adressée au responsable de la filière. */
class RM05Test extends StageIntegrationTest {

    private static final String FILTRE = "eventType = 'STAGE_A_RISQUE'";

    @Test
    void uneNoteSousHuitAlerteLeResponsable() throws Exception {
        try (JMSContext jms = connexions.createContext();
             JMSConsumer abonne = jms.createConsumer(jms.createTopic(EvenementRelais.TOPIC), FILTRE)) {
            noter(stageEnCours(), "ENTREPRISE", "7.99").andExpect(status().isOk());

            Message alerte = abonne.receive(10000);
            assertThat(alerte).as("alerte en moins de 10 s").isNotNull();
            assertThat(alerte.getBody(String.class))
                    .contains("\"destinataire\":\"responsable.gi@unicampus.ma\"", "7.99/20");
        }
    }

    @Test
    void unStageInterrompuAlerteLeResponsable() throws Exception {
        try (JMSContext jms = connexions.createContext();
             JMSConsumer abonne = jms.createConsumer(jms.createTopic(EvenementRelais.TOPIC), FILTRE)) {
            etape(stageEnCours(), "interruption", personnel("SCOLARITE"), "{\"motif\":\"Départ de l'entreprise\"}")
                    .andExpect(status().isOk());

            Message alerte = abonne.receive(10000);
            assertThat(alerte).isNotNull();
            assertThat(alerte.getBody(String.class)).contains("interrompu");
        }
    }

    @Test
    void huitSurVingtNAlertePas() throws Exception {
        noter(stageEnCours(), "ENTREPRISE", "8").andExpect(status().isOk());

        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM evenements_sortants WHERE type = 'STAGE_A_RISQUE'", Integer.class)).isZero();
    }
}
