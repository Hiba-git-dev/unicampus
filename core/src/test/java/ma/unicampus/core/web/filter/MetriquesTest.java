package ma.unicampus.core.web.filter;

import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class MetriquesTest {
    @Test
    void fournitTroisValeursPrometheusSepareesParLf() throws Exception {
        var reponse = new FakeHttp.Response();
        new Metriques().doGet(new FakeHttp.Request().proxy, reponse.proxy);
        String texte = reponse.body.toString(StandardCharsets.UTF_8);
        assertEquals("text/plain; version=0.0.4", reponse.contentType);
        assertFalse(texte.contains("\r"));
        assertTrue(texte.endsWith("\n"));
        var lignes = texte.lines().toList();
        assertEquals(3, lignes.size());
        for (String ligne : lignes) {
            String[] champs = ligne.split(" ");
            assertEquals(2, champs.length);
            assertTrue(champs[0].startsWith("campus_http_"));
            assertTrue(Double.parseDouble(champs[1]) >= 0);
        }
    }
}
