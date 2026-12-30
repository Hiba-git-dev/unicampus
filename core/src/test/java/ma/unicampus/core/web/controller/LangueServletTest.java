package ma.unicampus.core.web.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LangueServletTest {

    @Test
    void accepteLesCheminsLocaux() {
        assertTrue(LangueServlet.isLocalPath("/accueil"));
        assertTrue(LangueServlet.isLocalPath("/etudiants?page=2"));
    }

    @Test
    void refuseLesRedirectionsOuvertes() {
        assertFalse(LangueServlet.isLocalPath(null));
        assertFalse(LangueServlet.isLocalPath("https://example.com"));
        assertFalse(LangueServlet.isLocalPath("//example.com"));
        assertFalse(LangueServlet.isLocalPath("/\\example.com"));
        assertFalse(LangueServlet.isLocalPath("accueil"));
    }
}
