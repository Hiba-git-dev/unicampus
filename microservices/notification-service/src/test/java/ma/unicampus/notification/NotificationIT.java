package ma.unicampus.notification;

import com.jayway.jsonpath.JsonPath;
import com.sun.net.httpserver.HttpServer;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSContext;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import ma.unicampus.commun.evenements.EvenementRelais;
import ma.unicampus.communtest.IntegrationTest;
import ma.unicampus.notification.domain.NotificationRepository;
import ma.unicampus.notification.service.EnvoiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.MongoDBContainer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** F-25 à F-27 : MongoDB réel, Artemis embarqué, cœur simulé. */
class NotificationIT extends IntegrationTest {

    private static final List<String> JETONS_RECUS = new CopyOnWriteArrayList<>();
    private static final HttpServer COEUR = coeur();

    @ServiceConnection
    static final MongoDBContainer MONGO = new MongoDBContainer("mongo:7");

    static {
        MONGO.start();
    }

    @Autowired
    private ConnectionFactory connexions;
    @Autowired
    private NotificationRepository notifications;
    @MockitoBean
    private JavaMailSender mail;

    @DynamicPropertySource
    static void coeur(DynamicPropertyRegistry registre) {
        String url = "http://127.0.0.1:" + COEUR.getAddress().getPort();
        registre.add("unicampus.coeur.url", () -> url);
        registre.add("unicampus.notifications.delai", () -> "200");
        registre.add("SERVICE_CLIENT_SECRET", () -> "secret-de-test");
        registre.add("management.health.mail.enabled", () -> "false");
        registre.add("spring.security.oauth2.client.provider.keycloak.token-uri", () -> url + "/token");
    }

    @BeforeEach
    void vider() {
        notifications.deleteAll();
    }

    @Test
    void unEvenementDuCoeurDevientEmailTempsReelEtHistorique() throws Exception {
        publier("NOTES_PUBLIEES", null, "{\"etudiantId\":7,\"semestreId\":1,\"moyenne\":13.5,\"decision\":\"ADMIS\"}");

        ArgumentCaptor<SimpleMailMessage> email = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, timeout(10000)).send(email.capture());
        assertThat(email.getValue().getTo()).containsExactly("etudiant7@unicampus.ma");
        assertThat(email.getValue().getText()).doesNotContain("13.5");
        assertThat(JETONS_RECUS).contains("Bearer jeton-service");

        try (JMSContext jms = connexions.createContext()) {
            // Le sélecteur n'existe pas sur le corps : on ignore les messages des autres tests.
            var file = jms.createConsumer(jms.createQueue(EnvoiService.FILE_TEMPS_REEL));
            String corps;
            do {
                Message direct = file.receive(5000);
                assertThat(direct).as("message temps réel de l'étudiant 7").isNotNull();
                corps = direct.getBody(String.class);
            } while (!"etudiant7@unicampus.ma".equals(JsonPath.read(corps, "$.destinataire")));
            assertThat((String) JsonPath.read(corps, "$.titre")).isEqualTo("Notes publiées");
            assertThat((Boolean) JsonPath.read(corps, "$.lue")).isFalse();
        }

        String page = mvc.perform(avec(get("/api/v1/notifications?lue=false"), etudiant(7)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items", hasSize(1)))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(page, "$.items[0].id");

        mvc.perform(avec(put("/api/v1/notifications/" + id + "/lue"), etudiant(8))).andExpect(status().isNotFound());
        attendreEnvoyee();
        mvc.perform(avec(put("/api/v1/notifications/" + id + "/lue"), etudiant(7))).andExpect(status().isOk());
        mvc.perform(avec(get("/api/v1/notifications/non-lues"), etudiant(7)))
                .andExpect(jsonPath("$.nombre").value(0));
        mvc.perform(avec(get("/api/v1/notifications"), etudiant(8))).andExpect(jsonPath("$.total").value(0));
        mvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void unMessageRecuDeuxFoisNestEnvoyeQuUneFois() {
        String evenement = "{\"destinataire\":\"chef@unicampus.ma\",\"stagiaireId\":3,\"entreprise\":\"ACME\",\"motif\":\"note\"}";
        publier("STAGE_A_RISQUE", "evt-1", evenement);
        publier("STAGE_A_RISQUE", "evt-1", evenement);

        verify(mail, after(3000).times(1)).send(any(SimpleMailMessage.class));
        assertThat(notifications.count()).isEqualTo(1);
    }

    @Test
    void unServeurMailEnPanneEstReessaye() {
        doThrow(new MailSendException("panne")).doNothing().when(mail).send(any(SimpleMailMessage.class));
        publier("STAGE_A_RISQUE", "evt-2", "{\"destinataire\":\"chef@unicampus.ma\"}");

        verify(mail, timeout(15000).times(2)).send(any(SimpleMailMessage.class));
    }

    @Test
    void unMessageIllisibleFinitDansLaDlq() throws Exception {
        publier("NOTES_PUBLIEES", "evt-3", "{pas du json");

        try (JMSContext jms = connexions.createContext()) {
            Message rejete = jms.createConsumer(jms.createQueue("DLQ")).receive(15000);
            assertThat(rejete).isNotNull();
            assertThat(rejete.getBody(String.class)).isEqualTo("{pas du json");
        }
    }

    private void attendreEnvoyee() throws InterruptedException {
        for (int i = 0; i < 50 && notifications.findAll().stream()
                .anyMatch(n -> n.getStatut() != ma.unicampus.notification.domain.StatutEnvoi.ENVOYEE); i++) {
            Thread.sleep(100);
        }
    }

    private void publier(String type, String eventId, String corps) {
        try (JMSContext jms = connexions.createContext()) {
            TextMessage message = jms.createTextMessage(corps);
            message.setStringProperty("eventType", type);
            if (eventId != null) {
                message.setStringProperty("eventId", eventId);
            }
            jms.createProducer().send(jms.createTopic(EvenementRelais.TOPIC), message);
        } catch (jakarta.jms.JMSException e) {
            throw new IllegalStateException(e);
        }
    }

    private static HttpServer coeur() {
        try {
            HttpServer serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            serveur.createContext("/token", e -> repondre(e,
                    "{\"access_token\":\"jeton-service\",\"token_type\":\"Bearer\",\"expires_in\":300}"));
            serveur.createContext("/api/v1/etudiants/7", e -> {
                JETONS_RECUS.add(e.getRequestHeaders().getFirst("Authorization"));
                repondre(e, "{\"id\":7,\"email\":\"etudiant7@unicampus.ma\",\"telephone\":\"0600000000\",\"cne\":\"X\"}");
            });
            serveur.start();
            return serveur;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void repondre(com.sun.net.httpserver.HttpExchange echange, String corps) throws IOException {
        byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
        echange.getResponseHeaders().set("Content-Type", "application/json");
        echange.sendResponseHeaders(200, octets.length);
        echange.getResponseBody().write(octets);
        echange.close();
    }
}
