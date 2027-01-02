package ma.unicampus.gateway;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = {"eureka.client.enabled=false", "server.ssl.enabled=false",
        "WEB_CLIENT_SECRET=test-only", "TLS_PASSWORD=test-only"})
@AutoConfigureWebTestClient
@AutoConfigureObservability
class GatewayTest {
    @Autowired WebTestClient client;
    static HttpServer serveur;
    static RSAKey cle;
    static final String ISSUER = "http://localhost:8180/realms/unicampus";

    @DynamicPropertySource
    static void clePublique(DynamicPropertyRegistry config) throws Exception {
        cle = new RSAKeyGenerator(2048).keyID("tests").generate();
        serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext("/certs", e -> {
            byte[] corps = new JWKSet(cle.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            e.getResponseHeaders().add("Content-Type", "application/json");
            e.sendResponseHeaders(200, corps.length);
            try (var out = e.getResponseBody()) { out.write(corps); }
        });
        serveur.start();
        config.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> "http://127.0.0.1:" + serveur.getAddress().getPort() + "/certs");
    }

    @AfterAll static void arreter() {
        if (serveur != null) serveur.stop(0);
    }

    String jeton(RSAKey signature, String issuer, String audience, long delai) throws Exception {
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("tests").build(),
                new JWTClaimsSet.Builder().subject("test").issuer(issuer).audience(audience)
                        .expirationTime(Date.from(Instant.now().plusSeconds(delai))).build());
        jwt.sign(new RSASSASigner(signature));
        return jwt.serialize();
    }

    @Test
    void refuseExpirationEmetteurAudienceEtSignature() throws Exception {
        String api = "unicampus-api";
        for (var jwt : new String[]{jeton(cle, ISSUER, api, -600), jeton(cle, ISSUER, "autre", 300),
                jeton(cle, "http://autre.test", api, 300),
                jeton(new RSAKeyGenerator(2048).generate(), ISSUER, api, 300)}) {
            client.get().uri("/core/api/v1/etudiants/1").headers(h -> h.setBearerAuth(jwt))
                    .exchange().expectStatus().isUnauthorized();
        }
        // Une route inconnue renvoie 404 après authentification, sans connexion à un service.
        var valide = jeton(cle, ISSUER, api, 300);
        client.get().uri("/inconnu/api/v1/test").headers(h -> h.setBearerAuth(valide))
                .exchange().expectStatus().isNotFound();
    }

    @Test
    void refuseUnJetonSigneSansSujetAvantLeComptage() throws Exception {
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("tests").build(),
                new JWTClaimsSet.Builder().issuer(ISSUER).audience("unicampus-api")
                        .expirationTime(Date.from(Instant.now().plusSeconds(300))).build());
        jwt.sign(new RSASSASigner(cle));
        client.get().uri("/core/api/v1/etudiants/1").headers(h -> h.setBearerAuth(jwt.serialize()))
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void supervisionLimiteeAuxLecturesDeclarees() throws Exception {
        var jwt = jeton(cle, ISSUER, "unicampus-api", 300);
        client.get().uri("/actuator/prometheus").exchange().expectStatus().isOk();
        for (String chemin : new String[]{"/actuator/env", "/actuator/env/", "/actuator/health/",
                "/actuator/prometheus/", "/actuator/health/details"}) {
            client.get().uri(chemin).exchange().expectStatus().isUnauthorized();
            client.get().uri(chemin).headers(h -> h.setBearerAuth(jwt))
                    .exchange().expectStatus().isForbidden();
        }
        client.post().uri("/actuator/health").headers(h -> h.setBearerAuth(jwt))
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void connexionNavigateurNeDemandeQueLeScopeDuRealm() {
        client.get().uri("/oauth2/authorization/keycloak").exchange()
                .expectStatus().is3xxRedirection()
                .expectHeader().valueMatches("Location", "http://localhost:8180/realms/unicampus/.*[?&]scope=openid(&.*)?");
    }

    @Test
    void sansJetonLesApiNeRedirigentPasVersLeFormulaire() {
        for (String service : new String[]{"core", "library", "tuition", "internship", "notification"}) {
            client.get().uri("/" + service + "/api/v1/test").exchange().expectStatus().isUnauthorized();
        }
        client.get().uri("/core/").exchange().expectStatus().is3xxRedirection();
    }
}
