package ma.unicampus.internship;

import jakarta.jms.ConnectionFactory;
import ma.unicampus.communtest.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

abstract class StageIntegrationTest extends IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }

    protected static final String ENCADRANT = jeton("ENSEIGNANT", Map.of("email", "prof@unicampus.ma"));

    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected ConnectionFactory connexions;

    @BeforeEach
    void viderLaBase() {
        jdbc.execute("TRUNCATE evenements_sortants, conventions");
    }

    protected static String demande(long etudiant, LocalDate debut) {
        return """
                {"etudiantId":%d,"filiereCode":"GI","entreprise":"ACME","sujet":"Microservices",
                 "encadrantEmail":"prof@unicampus.ma","dateDebut":"%s","dateFin":"%s"}"""
                .formatted(etudiant, debut, debut.plusMonths(2));
    }

    /** Dépose la demande et attend que la file l'ait traitée. */
    protected long deposer(long etudiant, LocalDate debut) throws Exception {
        mvc.perform(json(post("/api/v1/conventions"), etudiant(etudiant), demande(etudiant, debut)))
                .andExpect(status().isAccepted());
        for (int i = 0; i < 100; i++) {
            List<Long> ids = jdbc.queryForList("SELECT id FROM conventions", Long.class);
            if (!ids.isEmpty()) {
                return ids.get(0);
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Demande non traitée");
    }

    protected long stageEnCours() throws Exception {
        long id = deposer(1, LocalDate.now(ZoneId.of("Africa/Casablanca")));
        etape(id, "validation", ENCADRANT, "").andExpect(status().isOk());
        etape(id, "signature", personnel("SCOLARITE"), "{\"signataire\":\"DRH ACME\"}").andExpect(status().isOk());
        etape(id, "demarrage", personnel("SCOLARITE"), "").andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT statut FROM conventions", String.class)).isEqualTo("EN_COURS");
        return id;
    }

    protected ResultActions etape(long id, String etape, String jeton, String corps) throws Exception {
        return mvc.perform(json(put("/api/v1/conventions/" + id + "/" + etape), jeton, corps));
    }

    protected ResultActions noter(long id, String source, String note) throws Exception {
        return mvc.perform(json(post("/api/v1/conventions/" + id + "/evaluations"), ENCADRANT,
                "{\"source\":\"" + source + "\",\"note\":" + note + "}"));
    }
}
