package ma.unicampus.core.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.EtudiantSearchCriteria;
import ma.unicampus.core.api.dto.PageResponse;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EtudiantsServletTest {

    /** Faux service E1 : enregistre les appels au lieu de toucher la base. */
    private static final class FakeEtudiantService extends EtudiantService {
        EtudiantSearchCriteria criteriaRecus;
        EtudiantRequest creationRecue;

        @Override
        public PageResponse<EtudiantResponse> rechercher(EtudiantSearchCriteria criteria) {
            criteriaRecus = criteria;
            return new PageResponse<>(List.of(), criteria.getPage(), criteria.getSize(), 0);
        }

        @Override
        public EtudiantResponse creer(EtudiantRequest request) {
            creationRecue = request;
            EtudiantResponse response = new EtudiantResponse();
            response.setId(42L);
            return response;
        }
    }

    private static final class FakeReferentielCache extends ReferentielCache {
        @Override
        public Map<Long, String> getFilieresParId() {
            return Map.of(1L, "GI");
        }
    }

    @Test
    void refuseLaListeSansRoleDeLecture() throws Exception {
        FakeEtudiantService service = new FakeEtudiantService();
        EtudiantsServlet servlet = new EtudiantsServlet(service, new FakeReferentielCache());
        FakeHttp.Request request = new FakeHttp.Request();
        request.servletPath = "/etudiants";
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doGet(request.proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
        assertNull(service.criteriaRecus);
    }

    @Test
    void refuseLaCreationSansRoleDEcriture() throws Exception {
        FakeEtudiantService service = new FakeEtudiantService();
        EtudiantsServlet servlet = new EtudiantsServlet(service, new FakeReferentielCache());
        FakeHttp.Request request = new FakeHttp.Request();
        request.servletPath = "/etudiants/nouveau";
        request.roles.add("ENSEIGNANT");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doPost(request.proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
        assertNull(service.creationRecue);
    }

    @Test
    void listeAvecRechercheEtPagination() throws Exception {
        FakeEtudiantService service = new FakeEtudiantService();
        EtudiantsServlet servlet = new EtudiantsServlet(service, new FakeReferentielCache());
        FakeHttp.Request request = new FakeHttp.Request();
        request.servletPath = "/etudiants";
        request.roles.add("SCOLARITE");
        request.parameters.put("nom", "  Alaoui ");
        request.parameters.put("page", "1");
        request.parameters.put("size", "10");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doGet(request.proxy, response.proxy);

        assertEquals("Alaoui", service.criteriaRecus.getNom());
        assertEquals(1, service.criteriaRecus.getPage());
        assertEquals(Boolean.TRUE, request.attributes.get("canWrite"));
        assertTrue(request.dispatcher.forwarded);
    }

    @Test
    void parseLesCriteresDeRecherche() {
        FakeHttp.Request request = new FakeHttp.Request();
        request.parameters.put("nom", "  Alaoui ");
        request.parameters.put("cne", " ");
        request.parameters.put("filiereId", "3");
        request.parameters.put("statut", "BOURSIER");
        request.parameters.put("page", "-2");
        request.parameters.put("size", "abc");

        EtudiantSearchCriteria criteria = EtudiantsServlet.parseCriteria(request.proxy);

        assertEquals("Alaoui", criteria.getNom());
        assertNull(criteria.getCne());
        assertEquals(3L, criteria.getFiliereId());
        assertEquals(EtudiantSearchCriteria.StatutEtudiant.BOURSIER, criteria.getStatut());
        assertEquals(0, criteria.getPage());
        assertEquals(EtudiantSearchCriteria.DEFAULT_SIZE, criteria.getSize());
    }

    @Test
    void valideLeFormulaire() {
        EtudiantRequest form = new EtudiantRequest();
        form.setEmail("pas-un-email");

        List<String> errors = EtudiantsServlet.validate(form, "2999-01-01");

        assertTrue(errors.contains("students.error.nom"));
        assertTrue(errors.contains("students.error.email"));
        assertTrue(errors.contains("students.error.filiere"));
        assertTrue(errors.contains("students.error.dateNaissance"));
    }

    @Test
    void creationValideRedirigeVersLeDetail() throws Exception {
        FakeEtudiantService service = new FakeEtudiantService();
        EtudiantsServlet servlet = new EtudiantsServlet(service, new FakeReferentielCache());
        FakeHttp.Request request = new FakeHttp.Request();
        request.servletPath = "/etudiants/nouveau";
        request.roles.add("SCOLARITE");
        request.parameters.put("nom", "Alaoui");
        request.parameters.put("prenom", "Sara");
        request.parameters.put("cin", "AB123456");
        request.parameters.put("cne", "CNE123");
        request.parameters.put("email", "sara@example.com");
        request.parameters.put("filiereId", "1");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doPost(request.proxy, response.proxy);

        assertEquals("Alaoui", service.creationRecue.getNom());
        assertEquals("/core/etudiants/detail?id=42", response.redirect);
        assertFalse(request.session.attributes.isEmpty());
    }
}
