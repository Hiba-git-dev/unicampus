package ma.unicampus.gateway;

import org.junit.jupiter.api.Test;
import java.util.stream.IntStream;
import java.net.InetSocketAddress;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.http.HttpStatus;
import reactor.core.publisher.Mono;
import static org.junit.jupiter.api.Assertions.*;

class RequetesTest {
    @Test
    void remplaceLesEntetesClientsEtConserveLaCorrelation() {
        var req = MockServerHttpRequest.get("/core/api/v1/etudiants/1")
                .remoteAddress(new InetSocketAddress("192.0.2.8", 4444))
                .header("Forwarded", "for=192.0.2.1")
                .header("X-Forwarded-For", "192.0.2.1")
                .header("X-Real-IP", "192.0.2.1")
                .header("X-Correlation-Id", "campus-42").build();
        var echange = MockServerWebExchange.from(req).mutate().principal(Mono.just(() -> "a")).build();
        var filtre = new Requetes();
        filtre.filter(echange, relais -> {
            var entetes = relais.getRequest().getHeaders();
            assertEquals("192.0.2.8", entetes.getFirst("X-Real-IP"));
            assertNull(entetes.getFirst("Forwarded"));
            assertNull(entetes.getFirst("X-Forwarded-For"));
            assertEquals("campus-42", entetes.getFirst("X-Correlation-Id"));
            relais.getResponse().setStatusCode(HttpStatus.OK);
            return relais.getResponse().setComplete();
        }).block();
        assertEquals(HttpStatus.OK, echange.getResponse().getStatusCode());
        assertEquals("campus-42", echange.getResponse().getHeaders().getFirst("X-Correlation-Id"));
    }

    @Test
    void centParMinuteParSujetSansDepassementConcurrent() {
        Requetes compteur = new Requetes();
        assertEquals(100, IntStream.range(0, 150).parallel().filter(i -> compteur.accepter("a", 2000)).count());
        assertTrue(compteur.accepter("b", 2000));
        assertFalse(compteur.accepter("a", 61999));
        assertTrue(compteur.accepter("a", 62000));
    }
}
