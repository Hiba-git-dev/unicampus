package ma.unicampus.core.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.InscriptionDtos;
import ma.unicampus.core.service.CatalogueService;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.InscriptionService;
import ma.unicampus.core.service.InscriptionWizardBean;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InscriptionsServletTest {

    private static final class FakeInscriptionService extends InscriptionService {
        InscriptionDtos.InscriptionRequest requeteRecue;

        @Override
        public List<InscriptionDtos.InscriptionResponse> listerParEtudiant(Long etudiantId) {
            return List.of();
        }

        @Override
        public InscriptionDtos.InscriptionResponse inscrire(InscriptionDtos.InscriptionRequest request) {
            requeteRecue = request;
            return null;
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
        public Map<Long, String> getFilieresParId() {
            return Map.of(1L, "GI");
        }
    }

    private FakeHttp.Request request(String path, String role) {
        FakeHttp.Request request = new FakeHttp.Request();
        request.servletPath = path;
        request.parameters.put("etudiantId", "7");
        if (role != null) {
            request.roles.add(role);
        }
        return request;
    }

    private InscriptionsServlet servlet(FakeInscriptionService inscriptions,
                                        InscriptionWizardBean wizard) {
        return new InscriptionsServlet(inscriptions, new FakeEtudiantService(),
                new CatalogueService(), new FakeCache(), () -> wizard);
    }

    @Test
    void refuseLectureSansRole() throws Exception {
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeInscriptionService(), new InscriptionWizardBean())
                .doGet(request("/inscriptions", "ETUDIANT").proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
    }

    @Test
    void afficheLesInscriptions() throws Exception {
        FakeHttp.Request request = request("/inscriptions", "ENSEIGNANT");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(new FakeInscriptionService(), new InscriptionWizardBean())
                .doGet(request.proxy, response.proxy);

        assertTrue(request.dispatcher.forwarded);
        assertEquals(Boolean.FALSE, request.attributes.get("canWrite"));
    }

    @Test
    void wizardEnSessionPuisValidation() throws Exception {
        InscriptionWizardBean wizard = new InscriptionWizardBean();
        InscriptionsServlet servlet = servlet(new FakeInscriptionService(), wizard);
        FakeHttp.Request demarrer = request("/inscriptions/demarrer", "SCOLARITE");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doPost(demarrer.proxy, response.proxy);

        assertEquals("/core/inscriptions?etudiantId=7", response.redirect);
        assertEquals("CHOIX_FILIERE", wizard.etat().etape());
        assertEquals(wizard, demarrer.session.attributes.get("ma.unicampus.core.web.WIZARD"));
    }

    @Test
    void inscriptionDirecteForceeAvecJustification() throws Exception {
        FakeInscriptionService inscriptions = new FakeInscriptionService();
        FakeHttp.Request request = request("/inscriptions/inscrire", "RESPONSABLE_FILIERE");
        request.parameters.put("moduleId", "3");
        request.parameters.put("forceeParResponsable", "on");
        request.parameters.put("justificationForcage", "Cas exceptionnel");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(inscriptions, new InscriptionWizardBean()).doPost(request.proxy, response.proxy);

        assertEquals(3L, inscriptions.requeteRecue.moduleId());
        assertTrue(inscriptions.requeteRecue.forceeParResponsable());
        assertEquals("Cas exceptionnel", inscriptions.requeteRecue.justificationForcage());
    }

    @Test
    void refuseEcritureSansRole() throws Exception {
        FakeInscriptionService inscriptions = new FakeInscriptionService();
        FakeHttp.Response response = new FakeHttp.Response();

        servlet(inscriptions, new InscriptionWizardBean())
                .doPost(request("/inscriptions/inscrire", "ENSEIGNANT").proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
        assertNull(inscriptions.requeteRecue);
    }
}
