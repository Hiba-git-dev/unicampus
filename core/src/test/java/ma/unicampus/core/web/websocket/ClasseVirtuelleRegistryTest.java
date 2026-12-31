package ma.unicampus.core.web.websocket;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClasseVirtuelleRegistryTest {

    @Test
    void presenceAppelAutomatique() {
        ClasseVirtuelleRegistry registry = new ClasseVirtuelleRegistry();
        assertEquals(java.util.List.of("fadoua"), registry.rejoindre(1L, "fadoua"));
        assertEquals(java.util.List.of("fadoua", "hiba"), registry.rejoindre(1L, "hiba"));
        assertEquals(java.util.List.of("hiba"), registry.quitter(1L, "fadoua"));
    }

    @Test
    void historiqueChatParSeance() {
        ClasseVirtuelleRegistry registry = new ClasseVirtuelleRegistry();
        registry.ajouterMessage(1L, "hiba", "Bonjour");
        registry.ajouterMessage(2L, "hiba", "Autre séance");
        assertEquals(1, registry.historique(1L).size());
        assertEquals("Bonjour", registry.historique(1L).get(0).texte());
    }

    @Test
    void messageVideRefuse() {
        ClasseVirtuelleRegistry registry = new ClasseVirtuelleRegistry();
        assertThrows(IllegalArgumentException.class, () -> registry.ajouterMessage(1L, "hiba", "  "));
    }

    @Test
    void jsonEchappeLeTexte() {
        ClasseVirtuelleRegistry registry = new ClasseVirtuelleRegistry();
        var message = registry.ajouterMessage(1L, "hiba", "a\"b");
        assertTrue(ClasseVirtuelleEndpoint.messageJson(message).contains("a\\\"b"));
        assertTrue(ClasseVirtuelleEndpoint.presenceJson(java.util.List.of("hiba")).contains("\"hiba\""));
    }
}
