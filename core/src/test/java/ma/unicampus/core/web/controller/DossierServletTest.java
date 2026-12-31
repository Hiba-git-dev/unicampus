package ma.unicampus.core.web.controller;

import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.api.dto.DossierAcademiqueRequest;
import ma.unicampus.core.api.dto.DossierAcademiqueResponse;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.PieceJustificativeResponse;
import ma.unicampus.core.domain.TypePieceJustificative;
import ma.unicampus.core.service.DossierAcademiqueService;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.MetierException;
import ma.unicampus.core.service.PieceJustificativeService;
import ma.unicampus.core.web.FakeHttp;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DossierServletTest {

    private static final class FakeDossierService extends DossierAcademiqueService {
        DossierAcademiqueRequest modificationRecue;

        @Override
        public DossierAcademiqueResponse trouverParEtudiantId(Long etudiantId) {
            DossierAcademiqueResponse response = new DossierAcademiqueResponse();
            response.setEtudiantId(etudiantId);
            response.setParcours("Informatique");
            response.setPromotion("2026");
            response.setCreditsEctsValides(60);
            return response;
        }

        @Override
        public DossierAcademiqueResponse creerOuMettreAJour(Long etudiantId, DossierAcademiqueRequest request) {
            modificationRecue = request;
            return trouverParEtudiantId(etudiantId);
        }
    }

    private static final class FakePieceService extends PieceJustificativeService {
        TypePieceJustificative typeRecu;
        String nomRecu;
        byte[] contenuRecu;

        @Override
        public PieceJustificativeResponse deposer(Long etudiantId, TypePieceJustificative type,
                                                  String nomOriginal, byte[] contenu) {
            typeRecu = type;
            nomRecu = nomOriginal;
            contenuRecu = contenu;
            return new PieceJustificativeResponse();
        }

        @Override
        public ContenuPiece telecharger(Long etudiantId, Long pieceId) {
            return new ContenuPiece("cni.pdf", "application/pdf",
                    "%PDF-1.4".getBytes(StandardCharsets.UTF_8));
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

    private FakeHttp.Request request(String path, String role) {
        FakeHttp.Request request = new FakeHttp.Request();
        request.servletPath = path;
        request.parameters.put("etudiantId", "7");
        if (role != null) {
            request.roles.add(role);
        }
        return request;
    }

    @Test
    void refuseLectureSansRole() throws Exception {
        DossierServlet servlet = new DossierServlet(new FakeDossierService(),
                new FakePieceService(), new FakeEtudiantService());
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doGet(request("/dossier", "ENSEIGNANT").proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
    }

    @Test
    void afficheLeDossier() throws Exception {
        DossierServlet servlet = new DossierServlet(new FakeDossierService(),
                new FakePieceService(), new FakeEtudiantService());
        FakeHttp.Request request = request("/dossier", "RESPONSABLE_FILIERE");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doGet(request.proxy, response.proxy);

        assertTrue(request.dispatcher.forwarded);
        assertEquals(Boolean.FALSE, request.attributes.get("canWrite"));
    }

    @Test
    void refuseEcritureSansRoleEcriture() throws Exception {
        FakeDossierService service = new FakeDossierService();
        DossierServlet servlet = new DossierServlet(service, new FakePieceService(), new FakeEtudiantService());
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doPost(request("/dossier/modifier", "RESPONSABLE_FILIERE").proxy, response.proxy);

        assertEquals(HttpServletResponse.SC_FORBIDDEN, response.error);
        assertNull(service.modificationRecue);
    }

    @Test
    void modifieLeDossier() throws Exception {
        FakeDossierService service = new FakeDossierService();
        DossierServlet servlet = new DossierServlet(service, new FakePieceService(), new FakeEtudiantService());
        FakeHttp.Request request = request("/dossier/modifier", "SCOLARITE");
        request.parameters.put("parcours", "Informatique");
        request.parameters.put("promotion", "2026");
        request.parameters.put("creditsEctsValides", "90");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doPost(request.proxy, response.proxy);

        assertEquals(90, service.modificationRecue.getCreditsEctsValides());
        assertEquals("/core/dossier?etudiantId=7", response.redirect);
    }

    @Test
    void uploadMultipartDeposeLaPiece() throws Exception {
        FakePieceService pieces = new FakePieceService();
        DossierServlet servlet = new DossierServlet(new FakeDossierService(), pieces, new FakeEtudiantService());
        FakeHttp.Request request = request("/dossier/piece/deposer", "SCOLARITE");
        request.parameters.put("type", "CNI");
        byte[] pdf = "%PDF-1.4 contenu".getBytes(StandardCharsets.UTF_8);
        request.part = FakeHttp.part("cni.pdf", pdf);
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doPost(request.proxy, response.proxy);

        assertEquals(TypePieceJustificative.CNI, pieces.typeRecu);
        assertEquals("cni.pdf", pieces.nomRecu);
        assertArrayEquals(pdf, pieces.contenuRecu);
        assertEquals("/core/dossier?etudiantId=7", response.redirect);
    }

    @Test
    void telechargementEnvoieLeFichier() throws Exception {
        DossierServlet servlet = new DossierServlet(new FakeDossierService(),
                new FakePieceService(), new FakeEtudiantService());
        FakeHttp.Request request = request("/dossier/piece/telecharger", "SCOLARITE");
        request.parameters.put("pieceId", "3");
        FakeHttp.Response response = new FakeHttp.Response();

        servlet.doGet(request.proxy, response.proxy);

        assertEquals("application/pdf", response.contentType);
        assertTrue(response.headers.get("Content-Disposition").contains("cni.pdf"));
        assertEquals("%PDF-1.4", response.body.toString(StandardCharsets.UTF_8));
    }
}
