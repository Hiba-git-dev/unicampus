package ma.unicampus.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigApplicationTest {

    @Autowired
    private TestRestTemplate http;

    @Test
    void sertLaConfigurationPartagee() {
        var reponse = http.getForEntity("/library-service/default", String.class);

        assertThat(reponse.getStatusCode().value()).isEqualTo(200);
        assertThat(reponse.getBody()).contains("http://discovery-service:8761/eureka/");
    }

    @Test
    void serviceEnBonneSante() {
        assertThat(http.getForObject("/actuator/health", String.class)).contains("UP");
    }
}
