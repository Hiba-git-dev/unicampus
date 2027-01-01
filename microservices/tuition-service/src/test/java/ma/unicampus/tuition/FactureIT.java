package ma.unicampus.tuition;

import com.jayway.jsonpath.JsonPath;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSContext;
import jakarta.jms.TextMessage;
import jakarta.xml.ws.WebServiceException;
import ma.unicampus.commun.evenements.EvenementRelais;
import ma.unicampus.communtest.IntegrationTest;
import ma.unicampus.tuition.ministere.BourseService;
import ma.unicampus.tuition.ministere.StatutBourse;
import ma.unicampus.tuition.service.FacturationService;
import ma.unicampus.tuition.service.FactureService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** F-22 à F-24 et panne du Ministère (RM-03). Barème de application.yml. */
class FactureIT extends IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }

    @MockitoBean
    private BourseService ministere;
    @Autowired
    private FacturationService facturation;
    @Autowired
    private FactureService factures;
    @Autowired
    private CircuitBreakerRegistry disjoncteurs;
    @Autowired
    private ConnectionFactory connexions;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void preparer() {
        jdbc.execute("TRUNCATE evenements_sortants, paiements, echeances, factures");
        disjoncteurs.circuitBreaker("ministere").reset();
    }

    @Test
    void unNonBoursierPaieLePleinTarifSansAppelAuMinistere() throws Exception {
        facturer(1, "AUTRE", false).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EMISE"))
                .andExpect(jsonPath("$.montantNet").value(40000))
                .andExpect(jsonPath("$.echeances", hasSize(3)));
        verify(ministere, never()).consulterBourse(any(), anyInt());
        facturer(1, "AUTRE", false).andExpect(status().isConflict());
    }

    @Test
    void laReductionDUneBourseTotaleEstPlafonnee() throws Exception {
        when(ministere.consulterBourse(any(), anyInt())).thenReturn(StatutBourse.TOTALE);

        facturer(1, "GI", true)
                .andExpect(jsonPath("$.reduction").value(30000))
                .andExpect(jsonPath("$.montantNet").value(15000));
    }

    @Test
    void ministereEnPannePuisRecalcul() throws Exception {
        when(ministere.consulterBourse(any(), anyInt())).thenThrow(new WebServiceException("panne"));
        long id = idDe(facturer(1, "AUTRE", true).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE_MINISTERE")));
        payer(id, personnel("COMPTABLE"), 100, "ESPECES").andExpect(status().isConflict());

        // Une deuxième panne ouvre le disjoncteur : le Ministère n'est plus appelé.
        facturation.recalculer();
        assertThat(disjoncteurs.circuitBreaker("ministere").getState()).isEqualTo(CircuitBreaker.State.OPEN);
        clearInvocations(ministere);
        facturation.recalculer();
        verify(ministere, never()).consulterBourse(any(), anyInt());

        reset(ministere);
        when(ministere.consulterBourse(any(), anyInt())).thenReturn(StatutBourse.PARTIELLE);
        disjoncteurs.circuitBreaker("ministere").reset();
        facturation.recalculer();
        mvc.perform(avec(get("/api/v1/factures/" + id), etudiant(1)))
                .andExpect(jsonPath("$.statut").value("EMISE"))
                .andExpect(jsonPath("$.montantNet").value(20000));
    }

    @Test
    void lInscriptionAdministrativeGenereLaFactureUneSeuleFois() throws Exception {
        String corps = requete(5, "AUTRE", false);
        publierInscription(corps);
        publierInscription(corps);

        for (int i = 0; i < 50 && compter("factures") == 0; i++) {
            Thread.sleep(100);
        }
        Thread.sleep(500);
        assertThat(compter("factures")).isEqualTo(1);
        assertThat(jdbc.queryForList("SELECT type FROM evenements_sortants", String.class))
                .containsExactly("FACTURE_EMISE");
    }

    @Test
    void paiementPartielPuisTotal() throws Exception {
        long id = idDe(facturer(1, "AUTRE", false));

        payer(id, etudiant(1), 15000, "CARTE").andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PARTIELLEMENT_PAYEE"))
                .andExpect(jsonPath("$.echeances[0].reste").value(0))
                .andExpect(jsonPath("$.reste").value(25000));
        payer(id, personnel("COMPTABLE"), 25001, "VIREMENT").andExpect(status().isConflict());
        payer(id, personnel("COMPTABLE"), 25000, "VIREMENT").andExpect(jsonPath("$.statut").value("PAYEE"));
    }

    @Test
    void reglesDePaiementDeLEtudiant() throws Exception {
        long id = idDe(facturer(1, "AUTRE", false));

        payer(id, etudiant(1), 100, "ESPECES").andExpect(status().isForbidden());
        payer(id, etudiant(2), 100, "CARTE").andExpect(status().isForbidden());
        payer(id, etudiant(1), -5, "CARTE").andExpect(status().isBadRequest());
        mvc.perform(json(post("/api/v1/factures/" + id + "/paiements"), etudiant(1),
                        "{\"montant\":100,\"mode\":\"CARTE\",\"jetonCarte\":\"carte-refusee\"}"))
                .andExpect(status().isPaymentRequired());
        assertThat(compter("paiements")).isZero();
        mvc.perform(avec(get("/api/v1/factures/" + id), etudiant(2))).andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/factures"), etudiant(1))).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/factures")).andExpect(status().isUnauthorized());
    }

    @Test
    void lesImpayesSontListesEtSignalesUneFois() throws Exception {
        long id = idDe(facturer(1, "AUTRE", false));
        jdbc.update("UPDATE echeances SET date_echeance = CURRENT_DATE - 10 WHERE rang = 1");
        payer(id, personnel("COMPTABLE"), 10000, "ESPECES");

        mvc.perform(avec(get("/api/v1/factures/impayes"), personnel("COMPTABLE")))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].reste").value(3333.33));
        assertThat(factures.signalerImpayes()).isEqualTo(1);
        assertThat(factures.signalerImpayes()).isZero();
    }

    @Test
    void factureEnPdf() throws Exception {
        long id = idDe(facturer(1, "AUTRE", false));
        byte[] pdf = mvc.perform(avec(get("/api/v1/factures/" + id + "/pdf"), etudiant(1)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();

        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    @Test
    void recouvrementPourLeTableauDeBord() throws Exception {
        long id = idDe(facturer(1, "AUTRE", false));
        facturer(2, "GI", false);
        payer(id, personnel("COMPTABLE"), 10000, "ESPECES");

        mvc.perform(avec(get("/api/v1/statistiques/recouvrement?filiere=AUTRE"), personnel("ADMIN")))
                .andExpect(jsonPath("$.facture").value(40000))
                .andExpect(jsonPath("$.taux").value(25.0));
        mvc.perform(avec(get("/api/v1/statistiques/recouvrement"), personnel("ADMIN")))
                .andExpect(jsonPath("$.facture").value(85000));
        mvc.perform(avec(get("/api/v1/statistiques/recouvrement"), etudiant(1))).andExpect(status().isForbidden());
    }

    private static String requete(long etudiant, String filiere, boolean boursier) {
        return """
                {"etudiantId":%d,"cne":"R13000000%d","filiereCode":"%s","etablissementCode":"ENSAM",
                 "boursier":%b,"annee":2026}""".formatted(etudiant, etudiant, filiere, boursier);
    }

    private ResultActions facturer(long etudiant, String filiere, boolean boursier) throws Exception {
        return mvc.perform(json(post("/api/v1/factures"), personnel("COMPTABLE"),
                requete(etudiant, filiere, boursier)));
    }

    private ResultActions payer(long id, String jeton, int montant, String mode) throws Exception {
        return mvc.perform(json(post("/api/v1/factures/" + id + "/paiements"), jeton,
                "{\"montant\":" + montant + ",\"mode\":\"" + mode + "\"}"));
    }

    private static long idDe(ResultActions reponse) throws Exception {
        return ((Number) JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private int compter(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
    }

    private void publierInscription(String corps) throws Exception {
        try (JMSContext jms = connexions.createContext()) {
            TextMessage message = jms.createTextMessage(corps);
            message.setStringProperty("eventType", "ETUDIANT_INSCRIT");
            jms.createProducer().send(jms.createTopic(EvenementRelais.TOPIC), message);
        }
    }
}
