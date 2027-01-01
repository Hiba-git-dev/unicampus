package ma.unicampus.core.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.api.dto.CatalogueDtos;
import ma.unicampus.core.domain.TypeSeance;
import ma.unicampus.core.service.CatalogueService;
import ma.unicampus.core.service.PlanningService;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CatalogueServletTest {

    private static final class FakeCatalogueService extends CatalogueService {
        CatalogueDtos.ModuleRequest moduleRecu;

        @Override
        public List<CatalogueDtos.SemestreResponse> listerSemestresParFiliere(Long filiereId) {
            return List.of(new CatalogueDtos.SemestreResponse(2L, "S1", 1, "2026-2027",
                    LocalDate.of(2026, 9, 1), LocalDate.of(2027, 1, 31), null, filiereId));
        }

        @Override
        public List<CatalogueDtos.ModuleResponse> listerModulesParSemestre(Long semestreId) {
            return List.of();
        }

        @Override
        public List<CatalogueDtos.SalleResponse> listerSalles() {
            return List.of();
        }

        @Override
        public CatalogueDtos.ModuleResponse creerModule(CatalogueDtos.ModuleRequest request) {
            moduleRecu = request;
            return null;
        }
    }

    private static final class FakePlanningService extends PlanningService {
        CatalogueDtos.SeanceRequest seanceRecue;

        @Override
        public List<CatalogueDtos.SeanceResponse> listerSeancesParGroupe(Long groupeId) {
            return List.of();
        }

        @Override
        public CatalogueDtos.SeanceResponse planifierSeance(CatalogueDtos.SeanceRequest request) {
            seanceRecue = request;
            return null;
        }
    }

    private static final class FakeCache extends ReferentielCache {
        @Override
        public Map<Long, String> getFilieresParId() {
            return Map.of(1L, "GI");
        }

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

    private CatalogueServlet servlet(FakeCatalogueService catalogue, FakePlanningService planning) {
        return new CatalogueServlet(catalogue, planning, new FakeCache());
    }

    @Test
    void refuseSansAuthentification() throws Exception {
        FakeHttp.Request request = request("/catalogue", null);
        request.principal = null;
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeCatalogueService(), new FakePlanningService()).doGet(request.proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
    }

    @Test
    void afficheSemestresDeLaFiliere() throws Exception {
        FakeHttp.Request request = request("/catalogue", "ETUDIANT");
        request.parameters.put("filiereId", "1");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeCatalogueService(), new FakePlanningService()).doGet(request.proxy, response.proxy);

        assertTrue(request.dispatcher.forwarded);
        assertEquals(1, ((List<?>) request.attributes.get("semestres")).size());
        assertEquals(Boolean.FALSE, request.attributes.get("canWrite"));
    }

    @Test
    void refuseCreationSansRoleEcriture() throws Exception {
        FakeCatalogueService catalogue = new FakeCatalogueService();
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(catalogue, new FakePlanningService())
                .doPost(request("/catalogue/module", "ETUDIANT").proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
        assertNull(catalogue.moduleRecu);
    }

    @Test
    void creeUnModule() throws Exception {
        FakeCatalogueService catalogue = new FakeCatalogueService();
        FakeHttp.Request request = request("/catalogue/module", "RESPONSABLE_FILIERE");
        request.parameters.putAll(Map.of("code", "M101", "intitule", "Algorithmique",
                "creditsEcts", "6", "capaciteMax", "120", "semestreId", "2"));
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(catalogue, new FakePlanningService()).doPost(request.proxy, response.proxy);

        assertEquals("M101", catalogue.moduleRecu.code());
        assertEquals("/core/catalogue?semestreId=2", response.redirect);
    }

    @Test
    void planifieUneSeance() throws Exception {
        FakePlanningService planning = new FakePlanningService();
        FakeHttp.Request request = request("/planning/seance", "SCOLARITE");
        request.parameters.putAll(Map.of("moduleId", "3", "enseignantId", "4", "groupeId", "9",
                "salleId", "5", "type", "CM",
                "dateDebut", "2026-09-07T08:00", "dateFin", "2026-09-07T10:00"));
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeCatalogueService(), planning).doPost(request.proxy, response.proxy);

        assertEquals(TypeSeance.CM, planning.seanceRecue.type());
        assertEquals("/core/planning?groupeId=9", response.redirect);
    }
}
