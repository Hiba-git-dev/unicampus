package ma.unicampus.core.web.controller;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import ma.unicampus.core.api.dto.DiplomeAnterieurRequest;
import ma.unicampus.core.api.dto.DossierAcademiqueRequest;
import ma.unicampus.core.api.dto.DossierAcademiqueResponse;
import ma.unicampus.core.api.dto.SanctionRequest;
import ma.unicampus.core.domain.TypePieceJustificative;
import ma.unicampus.core.domain.TypeSanction;
import ma.unicampus.core.service.DossierAcademiqueService;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.MetierException;
import ma.unicampus.core.service.PieceJustificativeService;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Dossier académique et pièces justificatives (F-02, F-04).
 *
 * <p>Lecture : ADMIN, SCOLARITE, RESPONSABLE_FILIERE (les sanctions sont
 * sensibles). Écriture, upload et suppression : ADMIN, SCOLARITE.
 * L'accès de l'étudiant à son propre dossier attend l'identité Keycloak (E4)
 * pour vérifier la propriété (S-07) ; il n'est pas ouvert ici.
 *
 * <p>L'upload est en multipart ; le contrôle de taille (10 Mo) et du type
 * réel par magic bytes (PDF/JPEG/PNG, S-15) est fait par le service E1.
 */
@WebServlet(name = "dossier", urlPatterns = {
        "/dossier",
        "/dossier/modifier",
        "/dossier/diplome/ajouter",
        "/dossier/diplome/supprimer",
        "/dossier/sanction/ajouter",
        "/dossier/sanction/desactiver",
        "/dossier/piece/deposer",
        "/dossier/piece/telecharger",
        "/dossier/piece/supprimer"
})
@MultipartConfig(maxFileSize = 10L * 1024L * 1024L, maxRequestSize = 11L * 1024L * 1024L)
public class DossierServlet extends HttpServlet {

    static final String[] READ_ROLES = {"ADMIN", "SCOLARITE", "RESPONSABLE_FILIERE"};
    static final String[] WRITE_ROLES = {"ADMIN", "SCOLARITE"};
    private static final String FLASH_ATTRIBUTE = "ma.unicampus.core.web.FLASH";

    @EJB
    private DossierAcademiqueService dossierService;

    @EJB
    private PieceJustificativeService pieceService;

    @EJB
    private EtudiantService etudiantService;

    public DossierServlet() {
    }

    DossierServlet(DossierAcademiqueService dossierService,
                   PieceJustificativeService pieceService,
                   EtudiantService etudiantService) {
        this.dossierService = dossierService;
        this.pieceService = pieceService;
        this.etudiantService = etudiantService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, READ_ROLES)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        if ("/dossier/piece/telecharger".equals(request.getServletPath())) {
            telecharger(request, response);
            return;
        }
        afficher(request, response, List.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, WRITE_ROLES)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        Long etudiantId = parseLong(request.getParameter("etudiantId"));
        if (etudiantId == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            String flash = switch (request.getServletPath()) {
                case "/dossier/modifier" -> modifier(request, etudiantId);
                case "/dossier/diplome/ajouter" -> ajouterDiplome(request, etudiantId);
                case "/dossier/diplome/supprimer" -> {
                    dossierService.supprimerDiplome(etudiantId, parseLong(request.getParameter("diplomeId")));
                    yield "dossier.flash.diplomeSupprime";
                }
                case "/dossier/sanction/ajouter" -> ajouterSanction(request, etudiantId);
                case "/dossier/sanction/desactiver" -> {
                    dossierService.desactiverSanction(etudiantId, parseLong(request.getParameter("sanctionId")));
                    yield "dossier.flash.sanctionDesactivee";
                }
                case "/dossier/piece/deposer" -> deposerPiece(request, etudiantId);
                case "/dossier/piece/supprimer" -> {
                    pieceService.supprimer(etudiantId, parseLong(request.getParameter("pieceId")));
                    yield "dossier.flash.pieceSupprimee";
                }
                default -> null;
            };
            if (flash == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            flash(request, flash);
            response.sendRedirect(request.getContextPath() + "/dossier?etudiantId=" + etudiantId);
        } catch (ValidationException e) {
            afficher(request, response, e.errors);
        } catch (MetierException e) {
            afficher(request, response, List.of(errorKey(e)));
        }
    }

    private void afficher(HttpServletRequest request, HttpServletResponse response, List<String> errors)
            throws ServletException, IOException {
        Long etudiantId = parseLong(request.getParameter("etudiantId"));
        if (etudiantId == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            request.setAttribute("etudiant", etudiantService.trouverParId(etudiantId));
        } catch (EtudiantService.EtudiantServiceException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        DossierAcademiqueResponse dossier = null;
        try {
            dossier = dossierService.trouverParEtudiantId(etudiantId);
        } catch (MetierException e) {
            if (e.getErrorCode() != MetierException.ErrorCode.NOT_FOUND) {
                throw e;
            }
        }
        request.setAttribute("dossier", dossier);
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, WRITE_ROLES));
        request.setAttribute("typesPiece", TypePieceJustificative.values());
        request.setAttribute("typesSanction", TypeSanction.values());
        request.setAttribute("errors", errors);
        request.setAttribute("flash", consumeFlash(request));
        request.getRequestDispatcher("/WEB-INF/views/dossier/dossier.jsp").forward(request, response);
    }

    private String modifier(HttpServletRequest request, Long etudiantId) {
        DossierAcademiqueRequest form = new DossierAcademiqueRequest();
        form.setParcours(trim(request.getParameter("parcours")));
        form.setPromotion(trim(request.getParameter("promotion")));
        form.setCreditsEctsValides(parseInt(request.getParameter("creditsEctsValides"), -1));
        List<String> errors = new ArrayList<>();
        if (isBlank(form.getParcours())) {
            errors.add("dossier.error.parcours");
        }
        if (isBlank(form.getPromotion())) {
            errors.add("dossier.error.promotion");
        }
        if (form.getCreditsEctsValides() < 0) {
            errors.add("dossier.error.credits");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        dossierService.creerOuMettreAJour(etudiantId, form);
        return "dossier.flash.modifie";
    }

    private String ajouterDiplome(HttpServletRequest request, Long etudiantId) {
        DiplomeAnterieurRequest form = new DiplomeAnterieurRequest();
        form.setIntitule(trim(request.getParameter("intitule")));
        form.setEtablissementOrigine(trim(request.getParameter("etablissementOrigine")));
        form.setAnneeObtention(parseInt(request.getParameter("anneeObtention"), 0));
        form.setMention(blankToNull(request.getParameter("mention")));
        List<String> errors = new ArrayList<>();
        if (isBlank(form.getIntitule()) || isBlank(form.getEtablissementOrigine())) {
            errors.add("dossier.error.diplome");
        }
        if (form.getAnneeObtention() < 1950 || form.getAnneeObtention() > 2100) {
            errors.add("dossier.error.annee");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        dossierService.ajouterDiplome(etudiantId, form);
        return "dossier.flash.diplomeAjoute";
    }

    private String ajouterSanction(HttpServletRequest request, Long etudiantId) {
        SanctionRequest form = new SanctionRequest();
        form.setType(parseEnum(TypeSanction.class, request.getParameter("type")));
        form.setMotif(trim(request.getParameter("motif")));
        form.setDateSanction(parseDate(request.getParameter("dateSanction")));
        form.setDateFin(parseDate(request.getParameter("dateFin")));
        List<String> errors = new ArrayList<>();
        if (form.getType() == null || isBlank(form.getMotif()) || form.getDateSanction() == null) {
            errors.add("dossier.error.sanction");
        }
        if (form.getDateFin() != null && form.getDateSanction() != null
                && form.getDateFin().isBefore(form.getDateSanction())) {
            errors.add("dossier.error.dateFin");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
        dossierService.ajouterSanction(etudiantId, form);
        return "dossier.flash.sanctionAjoutee";
    }

    private String deposerPiece(HttpServletRequest request, Long etudiantId)
            throws IOException, ServletException {
        TypePieceJustificative type = parseEnum(TypePieceJustificative.class, request.getParameter("type"));
        Part part = request.getPart("fichier");
        if (type == null || part == null || part.getSize() == 0) {
            throw new ValidationException(List.of("dossier.error.piece"));
        }
        byte[] contenu;
        try (InputStream in = part.getInputStream()) {
            contenu = in.readAllBytes();
        }
        pieceService.deposer(etudiantId, type, part.getSubmittedFileName(), contenu);
        return "dossier.flash.pieceDeposee";
    }

    private void telecharger(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Long etudiantId = parseLong(request.getParameter("etudiantId"));
        Long pieceId = parseLong(request.getParameter("pieceId"));
        if (etudiantId == null || pieceId == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        PieceJustificativeService.ContenuPiece piece;
        try {
            piece = pieceService.telecharger(etudiantId, pieceId);
        } catch (MetierException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String nom = URLEncoder.encode(piece.nomOriginal(), StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType(piece.typeMime());
        response.setContentLength(piece.contenu().length);
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + nom);
        try (ServletOutputStream out = response.getOutputStream()) {
            out.write(piece.contenu());
        }
    }

    private static String errorKey(MetierException e) {
        return switch (e.getErrorCode()) {
            case PAYLOAD_TOO_LARGE -> "dossier.error.taille";
            case UNSUPPORTED_MEDIA_TYPE -> "dossier.error.typeFichier";
            case NOT_FOUND -> "dossier.error.notFound";
            case CONFLICT -> "dossier.error.conflict";
            case BAD_REQUEST -> "dossier.error.badRequest";
        };
    }

    private void flash(HttpServletRequest request, String messageKey) {
        request.getSession(true).setAttribute(FLASH_ATTRIBUTE, messageKey);
    }

    private String consumeFlash(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object flash = session.getAttribute(FLASH_ATTRIBUTE);
        session.removeAttribute(FLASH_ATTRIBUTE);
        return flash instanceof String key ? key : null;
    }

    private static final class ValidationException extends RuntimeException {
        private final List<String> errors;

        private ValidationException(List<String> errors) {
            this.errors = errors;
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.trim());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static int parseInt(String value, int fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String blankToNull(String value) {
        String trimmed = trim(value);
        return trimmed == null || trimmed.isEmpty() ? null : trimmed;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
