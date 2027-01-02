package ma.unicampus.communtest;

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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base des tests d'intégration : broker Artemis embarqué et faux Keycloak.
 * Celui-ci publie une vraie clé publique, et les jetons sont réellement signés.
 */
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "spring.artemis.mode=embedded",
        "spring.artemis.embedded.persistent=false",
        "unicampus.evenements.delai=200"})
@AutoConfigureMockMvc
public abstract class IntegrationTest {

    protected static final String EMETTEUR = "http://keycloak.test/realms/unicampus";
    protected static final String AUDIENCE = "unicampus-api";
    protected static final RSAKey CLE = nouvelleCle();
    private static final HttpServer KEYCLOAK = keycloak();

    @Autowired
    protected MockMvc mvc;

    @DynamicPropertySource
    static void keycloak(DynamicPropertyRegistry registre) {
        String prefixe = "spring.security.oauth2.resourceserver.jwt.";
        registre.add(prefixe + "issuer-uri", () -> EMETTEUR);
        registre.add(prefixe + "jwk-set-uri", () -> "http://127.0.0.1:" + KEYCLOAK.getAddress().getPort());
        registre.add(prefixe + "audiences", () -> AUDIENCE);
    }

    @Test
    protected void limiteLesAccesPublicsDeSupervision() throws Exception {
        for (String chemin : List.of("/actuator/env", "/actuator/env/", "/actuator/health/",
                "/actuator/prometheus/", "/actuator/health/details")) {
            mvc.perform(get(chemin)).andExpect(status().isUnauthorized());
            mvc.perform(avec(get(chemin), personnel("ADMIN"))).andExpect(status().isForbidden());
        }
        mvc.perform(post("/actuator/health")).andExpect(status().isUnauthorized());
        mvc.perform(post("/v3/api-docs")).andExpect(status().isUnauthorized());
    }

    @Test
    protected void documentationInteractiveLocaleSansAccesAuxAutresRessources() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui.html"));
        mvc.perform(get("/swagger-ui.html").accept(MediaType.TEXT_HTML)).andExpect(status().isOk())
                .andExpect(content().string(containsString("/v3/api-docs")))
                .andExpect(content().string(containsString("/swagger-ui.html/scalar.js")));
        mvc.perform(get("/swagger-ui.html/scalar.js")).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/javascript"));
        mvc.perform(get("/swagger-ui/prive")).andExpect(status().isUnauthorized());
    }

    @Test
    protected void refuseLesJetonsInvalidesSurLesServicesMetier(
            @Value("${spring.application.name}") String service) throws Exception {
        String route = switch (service) {
            case "library-service" -> "/api/v1/ouvrages";
            case "notification-service" -> "/api/v1/notifications";
            case "tuition-service" -> "/api/v1/factures";
            case "internship-service" -> "/api/v1/conventions";
            default -> throw new IllegalArgumentException("Route à définir pour " + service);
        };
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['" + route + "'].get").exists());
        Instant futur = Instant.now().plusSeconds(300);
        mvc.perform(get(route)).andExpect(status().isUnauthorized());
        for (String jwt : List.of(
                signer(CLE, "ETUDIANT", Map.of(), AUDIENCE, EMETTEUR, Instant.now().minusSeconds(300)),
                signer(CLE, "ETUDIANT", Map.of(), "autre-api", EMETTEUR, futur),
                signer(CLE, "ETUDIANT", Map.of(), AUDIENCE, "http://autre.test", futur),
                signer(nouvelleCle(), "ETUDIANT", Map.of(), AUDIENCE, EMETTEUR, futur))) {
            mvc.perform(avec(get(route), jwt)).andExpect(status().isUnauthorized());
        }
    }

    protected static String personnel(String role) {
        return jeton(role, Map.of("email", role.toLowerCase() + "@unicampus.ma"));
    }

    protected static String etudiant(long id) {
        return jeton("ETUDIANT", Map.of("etudiantId", id, "email", "etudiant" + id + "@unicampus.ma"));
    }

    protected static String jeton(String role, Map<String, Object> claims) {
        return signer(CLE, role, claims, AUDIENCE, EMETTEUR, Instant.now().plusSeconds(300));
    }

    protected static MockHttpServletRequestBuilder avec(MockHttpServletRequestBuilder requete, String jeton) {
        return requete.header("Authorization", "Bearer " + jeton);
    }

    protected static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder requete, String jeton,
                                                        String corps) {
        return avec(requete, jeton).contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    protected static String signer(RSAKey cle, String role, Map<String, Object> claims, String audience,
                                   String emetteur, Instant expiration) {
        try {
            JWTClaimsSet.Builder contenu = new JWTClaimsSet.Builder()
                    .subject("utilisateur-test")
                    .issuer(emetteur)
                    .audience(audience)
                    .issueTime(Date.from(expiration.minusSeconds(600)))
                    .expirationTime(Date.from(expiration))
                    .claim("realm_access", Map.of("roles", List.of(role)));
            claims.forEach(contenu::claim);
            SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(),
                    contenu.build());
            jwt.sign(new RSASSASigner(cle));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
    }

    protected static RSAKey nouvelleCle() {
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
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
