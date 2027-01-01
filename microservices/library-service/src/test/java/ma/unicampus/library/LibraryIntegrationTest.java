package ma.unicampus.library;

import com.jayway.jsonpath.JsonPath;
import ma.unicampus.communtest.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** PostgreSQL 16 partagé par les tests, base vidée avant chacun. */
abstract class LibraryIntegrationTest extends IntegrationTest {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    static {
        POSTGRES.start();
    }

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void viderLaBase() {
        jdbc.execute("TRUNCATE evenements_sortants, reservations, prets, exemplaires, ouvrages");
    }

    protected long creer(String url, String jeton, String corps) throws Exception {
        String reponse = mvc.perform(json(post(url), jeton, corps))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(reponse, "$.id")).longValue();
    }

    protected long creerLivre(String isbn) throws Exception {
        return creer("/api/v1/ouvrages", personnel("BIBLIOTHECAIRE"),
                "{\"isbn\":\"" + isbn + "\",\"titre\":\"Effective Java\",\"auteur\":\"Joshua Bloch\"}");
    }

    protected long creerExemplaire(long ouvrageId, String codeBarres) throws Exception {
        return creer("/api/v1/ouvrages/" + ouvrageId + "/exemplaires", personnel("BIBLIOTHECAIRE"),
                "{\"codeBarres\":\"" + codeBarres + "\",\"etablissementCode\":\"ENSAM\",\"rayon\":\"A1\"}");
    }

    protected static MockHttpServletRequestBuilder biblio(MockHttpServletRequestBuilder requete) {
        return avec(requete, personnel("BIBLIOTHECAIRE"));
    }
}
