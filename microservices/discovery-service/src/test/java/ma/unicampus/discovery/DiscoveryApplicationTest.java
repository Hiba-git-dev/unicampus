package ma.unicampus.discovery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DiscoveryApplicationTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void annuaireRepond() {
        var reponse = http.getForEntity("/eureka/apps", String.class);

        assertThat(reponse.getStatusCode().value()).isEqualTo(200);
        assertThat(reponse.getBody()).contains("applications");
    }

    @Test
    void serviceEnBonneSante() {
        assertThat(http.getForObject("/actuator/health", String.class)).contains("UP");
    }
}
