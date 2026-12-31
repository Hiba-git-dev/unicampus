package ma.unicampus.core.web.websocket;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NotificationsRegistryTest {

    @Test
    void publieEtListeParUtilisateur() {
        NotificationsRegistry registry = new NotificationsRegistry();
        registry.publier("fadoua", "NOTES", "Notes publiées", "Module Java", "/notes");
        registry.publier("hiba", "INFO", "Autre", "", null);
        assertEquals(1, registry.lister("fadoua").size());
        assertEquals(1, registry.nonLues("fadoua"));
    }

    @Test
    void marquerLue() {
        NotificationsRegistry registry = new NotificationsRegistry();
        var notification = registry.publier("fadoua", "INFO", "Titre", "", null);
        assertTrue(registry.marquerLue("fadoua", notification.id()));
        assertEquals(0, registry.nonLues("fadoua"));
        assertFalse(registry.marquerLue("fadoua", 999L));
    }

    @Test
    void destinataireObligatoire() {
        NotificationsRegistry registry = new NotificationsRegistry();
        assertThrows(IllegalArgumentException.class,
                () -> registry.publier(" ", "INFO", "Titre", "", null));
    }

    @Test
    void jsonNotification() {
        NotificationsRegistry registry = new NotificationsRegistry();
        var notification = registry.publier("fadoua", "NOTES", "A\"B", "msg", null);
        String json = NotificationsEndpoint.notificationJson(notification);
        assertTrue(json.contains("\"lue\":false"));
        assertTrue(json.contains("A\\\"B"));
    }
}
