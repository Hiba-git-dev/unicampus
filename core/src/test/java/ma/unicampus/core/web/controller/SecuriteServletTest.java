package ma.unicampus.core.web.controller;

import ma.unicampus.core.security.Administration;
import ma.unicampus.core.security.Journal;
import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;
import java.time.*;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecuriteServletTest {
    private final SecuriteServlet servlet = new SecuriteServlet();
    private final FakeHttp.Request req = new FakeHttp.Request();
    private final FakeHttp.Response res = new FakeHttp.Response();

    SecuriteServletTest() {
        servlet.administration = mock(Administration.class);
        servlet.horloge = Clock.fixed(Instant.parse("2026-09-02T14:00:00Z"), ZoneOffset.UTC);
        servlet.journal = mock(Journal.class);
    }

    @Test
    void refuseLectureEtExportSansAdmin() throws Exception {
        req.roles.add("ENSEIGNANT");
        for (String path : List.of("/administration", "/administration/export")) {
            req.servletPath = path;
            servlet.doGet(req.proxy, res.proxy);
            assertEquals(403, res.error);
        }
        verifyNoInteractions(servlet.journal);
    }

    @Test
    void transmetLesFiltresEtLeCurseur() throws Exception {
        req.servletPath = "/administration";
        req.roles.add("ADMIN");
        req.parameters.putAll(Map.of("acteur", " demo ", "resultat", "REFUS", "avant", "85"));
        servlet.doGet(req.proxy, res.proxy);
        verify(servlet.journal).lire(85L, 50, new Journal.Filtre("demo", "", "REFUS"));
        assertTrue(req.dispatcher.forwarded);
        req.parameters.put("avant", "incorrect");
        servlet.doGet(req.proxy, res.proxy);
        assertEquals(400, res.error);
    }

    @Test
    void deleguerEtInterdireAutoAttributionDesDroits() throws Exception {
        req.servletPath = "/delegations";
        req.roles.add("ENSEIGNANT");
        servlet.doGet(req.proxy, res.proxy);
        assertEquals("2026-09-02", req.attributes.get("debut"));
        req.parameters.putAll(Map.of("moduleId","2","delegueId","3","debut","2026-09-03","jours","10"));
        servlet.doPost(req.proxy, res.proxy);
        verify(servlet.administration).deleguer(new Administration.Delegation(2L, 3L, LocalDate.of(2026,9,3), 10));
        req.servletPath = "/administration";
        servlet.doPost(req.proxy, res.proxy);
        assertEquals(403, res.error);
        verifyNoMoreInteractions(servlet.administration);
    }

    @Test
    void enregistreLesDeuxStructures() throws Exception {
        req.roles.add("ADMIN");
        req.servletPath = "/administration";
        req.parameters.putAll(Map.of("nom", "Sciences", "type", "site", "code", "SC"));
        servlet.doPost(req.proxy, res.proxy);
        verify(servlet.administration).etablissement(null, "SC", "Sciences");
        req.parameters.putAll(Map.of("nom", "Génie", "type", "filiere", "code", "GI", "id", "3", "etablissementId", "2"));
        servlet.doPost(req.proxy, res.proxy);
        verify(servlet.administration).enregistrerFiliere(3L, new Administration.Donnees("GI", "Génie", 2L));
    }
}
