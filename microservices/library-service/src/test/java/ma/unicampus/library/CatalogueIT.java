package ma.unicampus.library;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import ma.unicampus.library.repository.ExemplaireRepository;
import ma.unicampus.library.repository.OuvrageRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * API complète sur PostgreSQL 16. Un petit serveur HTTP joue le rôle de
 * Keycloak : il publie une clé publique, et les jetons sont réellement signés.
 */
@SpringBootTest(properties = {"spring.cloud.config.enabled=false", "eureka.client.enabled=false"})
@AutoConfigureMockMvc
@Testcontainers
class CatalogueIT {

    private static final String EMETTEUR = "http://keycloak.test/realms/unicampus";
    private static final String AUDIENCE = "unicampus-api";
    private static final String LIVRE = """
            {"isbn":"9780134685991","titre":"Effective Java","auteur":"Joshua Bloch",
             "categorie":"Informatique","anneePublication":2018}""";

    private static final RSAKey CLE = cle();
    private static final HttpServer KEYCLOAK = keycloak();

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16");

    @Autowired
    private MockMvc mvc;
    @Autowired
    private OuvrageRepository ouvrages;
    @Autowired
    private ExemplaireRepository exemplaires;

    @DynamicPropertySource
    static void proprietes(DynamicPropertyRegistry registre) {
        String prefixe = "spring.security.oauth2.resourceserver.jwt.";
        registre.add(prefixe + "issuer-uri", () -> EMETTEUR);
        registre.add(prefixe + "jwk-set-uri", () -> "http://127.0.0.1:" + KEYCLOAK.getAddress().getPort());
        registre.add(prefixe + "audiences", () -> AUDIENCE);
    }

    @BeforeEach
    void viderLaBase() {
        exemplaires.deleteAll();
        ouvrages.deleteAll();
    }

    @AfterAll
    static void arreter() {
        KEYCLOAK.stop(0);
    }

    @Test
    void parcoursCompletDuCatalogue() throws Exception {
        long id = creerLivre();

        String exemplaire = mvc.perform(json(post("/api/v1/ouvrages/" + id + "/exemplaires"),
                        "{\"codeBarres\":\"CB-1\",\"etablissementCode\":\"ENSAM\",\"rayon\":\"A1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("DISPONIBLE"))
                .andReturn().getResponse().getContentAsString();
        Number exemplaireId = JsonPath.read(exemplaire, "$.id");

        mvc.perform(json(put("/api/v1/exemplaires/" + exemplaireId + "/localisation"),
                        "{\"etablissementCode\":\"FST\",\"rayon\":\"B2\"}"))
                .andExpect(status().isOk());

        mvc.perform(avec(get("/api/v1/ouvrages/" + id + "/exemplaires"), jeton("ETUDIANT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].etablissementCode").value("FST"))
                .andExpect(jsonPath("$[0].rayon").value("B2"));
    }

    @Test
    void rechercheParTitreAuteurEtEtablissement() throws Exception {
        long id = creerLivre();
        mvc.perform(json(post("/api/v1/ouvrages/" + id + "/exemplaires"),
                "{\"codeBarres\":\"CB-1\",\"etablissementCode\":\"ENSAM\",\"rayon\":\"A1\"}"));

        verifierTotal("", 1);
        verifierTotal("?titre=JAVA&auteur=bloch&etablissement=ENSAM", 1);
        verifierTotal("?titre=python", 0);
        verifierTotal("?etablissement=FST", 0);
        // "%" est cherché tel quel, pas comme un joker SQL.
        verifierTotal("?titre=%25", 0);
    }

    @Test
    void erreursMetier() throws Exception {
        creerLivre();

        mvc.perform(json(post("/api/v1/ouvrages"), LIVRE)).andExpect(status().isConflict());
        mvc.perform(json(post("/api/v1/ouvrages"), "{\"isbn\":\"abc\"}")).andExpect(status().isBadRequest());
        mvc.perform(avec(get("/api/v1/ouvrages?size=1000"), jeton("ETUDIANT"))).andExpect(status().isBadRequest());
        mvc.perform(avec(get("/api/v1/ouvrages/999999"), jeton("ETUDIANT"))).andExpect(status().isNotFound());
    }

    @Test
    void refuseSansJetonValide() throws Exception {
        mvc.perform(get("/api/v1/ouvrages")).andExpect(status().isUnauthorized());

        Instant futur = Instant.now().plusSeconds(300);
        refuser(signer(CLE, "ETUDIANT", AUDIENCE, EMETTEUR, Instant.now().minusSeconds(300)));
        refuser(signer(CLE, "ETUDIANT", "autre-api", EMETTEUR, futur));
        refuser(signer(CLE, "ETUDIANT", AUDIENCE, "http://pirate.test", futur));
        refuser(signer(cle(), "ETUDIANT", AUDIENCE, EMETTEUR, futur));
    }

    @Test
    void appliqueLesRoles() throws Exception {
        mvc.perform(avec(post("/api/v1/ouvrages"), jeton("ETUDIANT"))
                        .contentType(MediaType.APPLICATION_JSON).content(LIVRE))
                .andExpect(status().isForbidden());
        mvc.perform(avec(get("/api/v1/ouvrages"), jeton("COMPTABLE"))).andExpect(status().isForbidden());
    }

    @Test
    void santeEtDocumentationPubliques() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("UniCampus Library API"));
    }

    private long creerLivre() throws Exception {
        String corps = mvc.perform(json(post("/api/v1/ouvrages"), LIVRE))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(corps, "$.id")).longValue();
    }

    private void verifierTotal(String criteres, int total) throws Exception {
        mvc.perform(avec(get(java.net.URI.create("/api/v1/ouvrages" + criteres)), jeton("ETUDIANT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(total));
    }

    private void refuser(String jeton) throws Exception {
        mvc.perform(avec(get("/api/v1/ouvrages"), jeton)).andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requete, String corps) {
        return avec(requete, jeton("BIBLIOTHECAIRE")).contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    private static MockHttpServletRequestBuilder avec(MockHttpServletRequestBuilder requete, String jeton) {
        return requete.header("Authorization", "Bearer " + jeton);
    }

    private static String jeton(String role) {
        return signer(CLE, role, AUDIENCE, EMETTEUR, Instant.now().plusSeconds(300));
    }

    private static String signer(RSAKey cle, String role, String audience, String emetteur, Instant expiration) {
        try {
            SignedJWT jwt = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(),
                    new JWTClaimsSet.Builder()
                            .subject("utilisateur-test")
                            .issuer(emetteur)
                            .audience(audience)
                            .issueTime(Date.from(expiration.minusSeconds(600)))
                            .expirationTime(Date.from(expiration))
                            .claim("realm_access", Map.of("roles", List.of(role)))
                            .build());
            jwt.sign(new RSASSASigner(cle));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static RSAKey cle() {
        try {
            return new RSAKeyGenerator(2048).keyID("test").generate();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    private static HttpServer keycloak() {
        try {
            byte[] cles = new JWKSet(CLE.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            HttpServer serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            serveur.createContext("/", echange -> {
                echange.getResponseHeaders().set("Content-Type", "application/json");
                echange.sendResponseHeaders(200, cles.length);
                echange.getResponseBody().write(cles);
                echange.close();
            });
            serveur.start();
            return serveur;
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
