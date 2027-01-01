package ma.unicampus.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = {"eureka.client.enabled=false", "server.ssl.enabled=false",
        "WEB_CLIENT_SECRET=test-only", "TLS_PASSWORD=test-only"})
@AutoConfigureWebTestClient
class GatewayTest {
    @Autowired WebTestClient client;

    @Test
    void sansJetonLesApiNeRedirigentPasVersLeFormulaire() {
        for (String service : new String[]{"core", "library", "tuition", "internship", "notification"}) {
            client.get().uri("/" + service + "/api/v1/test").exchange().expectStatus().isUnauthorized();
        }
        client.get().uri("/core/").exchange().expectStatus().is3xxRedirection();
    }
}
