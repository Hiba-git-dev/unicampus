package ma.unicampus.core.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.ExamenDtos;
import ma.unicampus.core.domain.DecisionDeliberation;
import ma.unicampus.core.domain.SessionExamen;
import ma.unicampus.core.service.DeliberationService;
import ma.unicampus.core.service.DocumentPdfService;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.ExamenService;
import ma.unicampus.core.service.NoteService;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExamensServletTest {

    private static final class FakeNoteService extends NoteService {
        ExamenDtos.NoteRequest noteRecue;

        @Override
        public List<ExamenDtos.NoteResponse> listerParEtudiantEtSemestre(Long etudiantId, Long semestreId) {
            return List.of();
        }

        @Override
        public ExamenDtos.NoteResponse saisir(ExamenDtos.NoteRequest request) {
            noteRecue = request;
            return null;
        }
    }

    private static final class FakeDeliberationService extends DeliberationService {
        @Override
        public ExamenDtos.DeliberationResponse deliberer(Long etudiantId, Long semestreId) {
            return new ExamenDtos.DeliberationResponse(1L, etudiantId, semestreId, "S1",
                    12.5, DecisionDeliberation.ADMIS, List.of(), null);
        }
    }

    private static final class FakePdfService extends DocumentPdfService {
        @Override
        public byte[] genererAttestationScolarite(Long etudiantId) {
            return "%PDF-attestation".getBytes(StandardCharsets.UTF_8);
        }
    }

    private static final class FakeEtudiantService extends EtudiantService {
        @Override
        public EtudiantResponse trouverParId(Long id) {
            EtudiantResponse response = new EtudiantResponse();
            response.setId(id);
            response.setNom("Alaoui");
            response.setPrenom("Sara");
            return response;
        }
    }

    private static final class FakeCache extends ReferentielCache {
        @Override
        public Map<Long, String> getSallesParId() {
            return Map.of(5L, "A101");
        }
    }

    private FakeHttp.Request request(String path, String role) {
        FakeHttp.Request request = new FakeHttp.Request();
        request.servletPath = path;
        request.principal = (Principal) () -> "fadoua";
        if (role != null) {
            request.roles.add(role);
        }
        return request;
    }

    private ExamensServlet servlet(FakeNoteService notes) {
        return new ExamensServlet(new ExamenService(), notes, new FakeDeliberationService(),
                new FakePdfService(), new FakeEtudiantService(), new FakeCache());
    }

    @Test
    void refuseNotesSansRole() throws Exception {
        FakeHttp.Request request = request("/notes", "ETUDIANT");
        request.parameters.put("etudiantId", "7");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeNoteService()).doGet(request.proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
    }

    @Test
    void separeAbsenceDeRoleAutreDossierEtDossierPersonnel() throws Exception {
        for (String role : new String[]{"ADMIN", "COMPTABLE", "BIBLIOTHECAIRE", null, "ETUDIANT"}) {
            var requete = request("/notes", role);
            requete.parameters.put("etudiantId", "7");
            requete.attributes.put("monEtudiantId", 8L);
            var reponse = new FakeHttp.Response();
            servlet(new FakeNoteService()).doGet(requete.proxy, reponse.proxy);
            assertEquals(403, reponse.error);
        }
        var soi = request("/notes", "ETUDIANT");
        soi.attributes.put("monEtudiantId", 7L);
        soi.parameters.put("etudiantId", "7");
        servlet(new FakeNoteService()).doGet(soi.proxy, new FakeHttp.Response().proxy);
        assertTrue(soi.dispatcher.forwarded);
        assertEquals(false, soi.attributes.get("canWrite"));
    }

    @Test
    void saisitUneNote() throws Exception {
        FakeNoteService notes = new FakeNoteService();
        FakeHttp.Request request = request("/notes/saisir", "ENSEIGNANT");
        request.parameters.putAll(Map.of("etudiantId", "7", "semestreId", "2",
                "moduleId", "3", "session", "NORMALE", "valeur", "14,5"));
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(notes).doPost(request.proxy, response.proxy);

        assertEquals(SessionExamen.NORMALE, notes.noteRecue.session());
        assertEquals(14.5, notes.noteRecue.valeur());
        assertEquals("/core/notes?etudiantId=7&semestreId=2", response.redirect);
    }

    @Test
    void refuseNoteHorsBareme() throws Exception {
        FakeNoteService notes = new FakeNoteService();
        FakeHttp.Request request = request("/notes/saisir", "ENSEIGNANT");
        request.parameters.putAll(Map.of("etudiantId", "7", "semestreId", "2",
                "moduleId", "3", "session", "NORMALE", "valeur", "25"));
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(notes).doPost(request.proxy, response.proxy);

        assertNull(notes.noteRecue);
        assertTrue(request.dispatcher.forwarded);
    }

    @Test
    void deliberationReserveeAuResponsable() throws Exception {
        FakeHttp.Request request = request("/notes/deliberer", "ENSEIGNANT");
        request.parameters.putAll(Map.of("etudiantId", "7", "semestreId", "2"));
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeNoteService()).doPost(request.proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
    }

    @Test
    void attestationPdfTelechargee() throws Exception {
        FakeHttp.Request request = request("/notes/attestation", "SCOLARITE");
        request.parameters.put("etudiantId", "7");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeNoteService()).doGet(request.proxy, response.proxy);

        assertEquals("application/pdf", response.contentType);
        assertEquals("%PDF-attestation", response.body.toString(StandardCharsets.UTF_8));
    }
}
