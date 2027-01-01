package ma.unicampus.gateway;

import org.junit.jupiter.api.Test;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;

class RequetesTest {
    @Test
    void centParMinuteParSujetSansDepassementConcurrent() {
        Requetes compteur = new Requetes();
        assertEquals(100, IntStream.range(0, 150).parallel().filter(i -> compteur.accepter("a", 2000)).count());
        assertTrue(compteur.accepter("b", 2000));
        assertFalse(compteur.accepter("a", 61999));
        assertTrue(compteur.accepter("a", 62000));
    }
}
