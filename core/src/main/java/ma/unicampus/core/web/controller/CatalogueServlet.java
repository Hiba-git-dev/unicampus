package ma.unicampus.core.web.controller;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.unicampus.core.api.dto.CatalogueDtos;
import ma.unicampus.core.domain.TypeSalle;
import ma.unicampus.core.domain.TypeSeance;
import ma.unicampus.core.service.CatalogueService;
import ma.unicampus.core.service.MetierException;
import ma.unicampus.core.service.PlanningService;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Catalogue académique et planning (F-06) : filières, semestres, modules,
 * salles, groupes et séances, au-dessus des services E1.
 *
 * <p>Lecture : tout utilisateur authentifié. Écriture : ADMIN,
 * RESPONSABLE_FILIERE, SCOLARITE (contrôle serveur S-06).
 * La détection des conflits de salle/enseignant/groupe est faite par
 * PlanningService (RM-02) ; l'erreur est affichée à l'utilisateur.
 */
@WebServlet(name = "catalogue", urlPatterns = {
        "/catalogue",
        "/catalogue/etablissement",
        "/catalogue/semestre",
        "/catalogue/module",
        "/catalogue/groupe",
        "/catalogue/salle",
        "/planning",
        "/planning/seance"
})
public class CatalogueServlet extends HttpServlet {

    static final String[] WRITE_ROLES = {"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE"};
    private static final String FLASH_ATTRIBUTE = "ma.unicampus.core.web.FLASH";

    @EJB
    private CatalogueService catalogueService;

    @EJB
    private PlanningService planningService;

    @EJB
    private ReferentielCache referentielCache;

    public CatalogueServlet() {
    }

    CatalogueServlet(CatalogueService catalogueService, PlanningService planningService,
                     ReferentielCache referentielCache) {
        this.catalogueService = catalogueService;
        this.planningService = planningService;
        this.referentielCache = referentielCache;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (request.getUserPrincipal() == null) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        if ("/planning".equals(request.getServletPath())) {
            afficherPlanning(request, response, List.of());
        } else {
            afficherCatalogue(request, response, List.of());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, WRITE_ROLES)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            String flash = switch (request.getServletPath()) {
                case "/catalogue/etablissement" -> {
                    catalogueService.creerEtablissement(new CatalogueDtos.EtablissementRequest(
                            required(request, "code"), required(request, "nom"),
                            blankToNull(request.getParameter("rue")), blankToNull(request.getParameter("ville")),
                            blankToNull(request.getParameter("codePostal")), blankToNull(request.getParameter("pays"))));
                    yield "catalogue.flash.etablissement";
                }
                case "/catalogue/semestre" -> {
                    catalogueService.creerSemestre(new CatalogueDtos.SemestreRequest(
                            required(request, "code"), positiveInt(request, "numero"),
                            required(request, "anneeUniversitaire"),
                            requiredDate(request, "dateDebut"), requiredDate(request, "dateFin"),
                            parseDate(request.getParameter("dateEcheanceInscription")),
                            requiredLong(request, "filiereId")));
                    yield "catalogue.flash.semestre";
                }
                case "/catalogue/module" -> {
                    catalogueService.creerModule(new CatalogueDtos.ModuleRequest(
                            required(request, "code"), required(request, "intitule"),
                            positiveInt(request, "creditsEcts"), parseDouble(request.getParameter("coefficient"), 1),
                            request.getParameter("optionnel") != null,
                            positiveInt(request, "capaciteMax"),
                            requiredLong(request, "semestreId"),
                            parseLong(request.getParameter("responsableId")), null));
                    yield "catalogue.flash.module";
                }
                case "/catalogue/groupe" -> {
                    catalogueService.creerGroupe(new CatalogueDtos.GroupeRequest(
                            required(request, "code"), required(request, "libelle"),
                            positiveInt(request, "capacite"), requiredLong(request, "semestreId")));
                    yield "catalogue.flash.groupe";
                }
                case "/catalogue/salle" -> {
                    catalogueService.creerSalle(new CatalogueDtos.SalleRequest(
                            required(request, "code"), required(request, "nom"),
                            positiveInt(request, "capacite"),
                            requiredEnum(request, "type", TypeSalle.class),
                            requiredLong(request, "etablissementId")));
                    yield "catalogue.flash.salle";
                }
                case "/planning/seance" -> {
                    planningService.planifierSeance(new CatalogueDtos.SeanceRequest(
                            requiredLong(request, "moduleId"), requiredLong(request, "enseignantId"),
                            requiredLong(request, "groupeId"), requiredLong(request, "salleId"),
                            requiredEnum(request, "type", TypeSeance.class),
                            requiredDateTime(request, "dateDebut"), requiredDateTime(request, "dateFin")));
                    yield "planning.flash.seance";
                }
                default -> null;
            };
            if (flash == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.getSession(true).setAttribute(FLASH_ATTRIBUTE, flash);
            String target = request.getServletPath().startsWith("/planning")
                    ? "/planning?groupeId=" + request.getParameter("groupeId")
                    : "/catalogue" + query(request);
            response.sendRedirect(request.getContextPath() + target);
        } catch (ValidationException e) {
            if (request.getServletPath().startsWith("/planning")) {
                afficherPlanning(request, response, List.of("catalogue.error.form"));
            } else {
                afficherCatalogue(request, response, List.of("catalogue.error.form"));
            }
        } catch (MetierException e) {
            if (request.getServletPath().startsWith("/planning")) {
                afficherPlanning(request, response, List.of(errorKey(e)));
            } else {
                afficherCatalogue(request, response, List.of(errorKey(e)));
            }
        }
    }

    private void afficherCatalogue(HttpServletRequest request, HttpServletResponse response,
                                   List<String> errors) throws ServletException, IOException {
        Long filiereId = parseLong(request.getParameter("filiereId"));
        Long semestreId = parseLong(request.getParameter("semestreId"));
        request.setAttribute("filieres", referentielCache.getFilieresParId());
        request.setAttribute("filiereId", filiereId);
        request.setAttribute("semestres", filiereId == null
                ? List.of() : catalogueService.listerSemestresParFiliere(filiereId));
        request.setAttribute("semestreId", semestreId);
        request.setAttribute("modules", semestreId == null
                ? List.of() : catalogueService.listerModulesParSemestre(semestreId));
        request.setAttribute("salles", catalogueService.listerSalles());
        request.setAttribute("typesSalle", TypeSalle.values());
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, WRITE_ROLES));
        request.setAttribute("errors", errors);
        request.setAttribute("flash", consumeFlash(request));
        request.getRequestDispatcher("/WEB-INF/views/catalogue/catalogue.jsp").forward(request, response);
    }

    private void afficherPlanning(HttpServletRequest request, HttpServletResponse response,
                                  List<String> errors) throws ServletException, IOException {
        Long groupeId = parseLong(request.getParameter("groupeId"));
        request.setAttribute("groupeId", groupeId);
        request.setAttribute("seances", groupeId == null
                ? List.of() : planningService.listerSeancesParGroupe(groupeId));
        request.setAttribute("salles", referentielCache.getSallesParId());
        request.setAttribute("typesSeance", TypeSeance.values());
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, WRITE_ROLES));
        request.setAttribute("errors", errors);
        request.setAttribute("flash", consumeFlash(request));
        request.getRequestDispatcher("/WEB-INF/views/catalogue/planning.jsp").forward(request, response);
    }

    private String query(HttpServletRequest request) {
        StringBuilder query = new StringBuilder();
        if (request.getParameter("filiereId") != null) {
            query.append("?filiereId=").append(request.getParameter("filiereId"));
        }
        if (request.getParameter("semestreId") != null) {
            query.append(query.isEmpty() ? "?" : "&").append("semestreId=")
                    .append(request.getParameter("semestreId"));
        }
        return query.toString();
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

    private static String errorKey(MetierException e) {
        return switch (e.getErrorCode()) {
            case CONFLICT -> "catalogue.error.conflict";
            case NOT_FOUND -> "catalogue.error.notFound";
            case BAD_REQUEST -> "catalogue.error.badRequest";
            case PAYLOAD_TOO_LARGE, UNSUPPORTED_MEDIA_TYPE -> "catalogue.error.badRequest";
        };
    }

    private static final class ValidationException extends RuntimeException {
    }

    private static String required(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            throw new ValidationException();
        }
        return value.trim();
    }

    private static Long requiredLong(HttpServletRequest request, String name) {
        Long value = parseLong(request.getParameter(name));
        if (value == null) {
            throw new ValidationException();
        }
        return value;
    }

    private static int positiveInt(HttpServletRequest request, String name) {
        try {
            int value = Integer.parseInt(required(request, name));
            if (value < 1) {
                throw new ValidationException();
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException();
        }
    }

    private static LocalDate requiredDate(HttpServletRequest request, String name) {
        LocalDate value = parseDate(request.getParameter(name));
        if (value == null) {
            throw new ValidationException();
        }
        return value;
    }

    private static LocalDateTime requiredDateTime(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            throw new ValidationException();
        }
        try {
            return LocalDateTime.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException();
        }
    }

    private static <E extends Enum<E>> E requiredEnum(HttpServletRequest request, String name, Class<E> type) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            throw new ValidationException();
        }
        try {
            return Enum.valueOf(type, value.trim());
        } catch (IllegalArgumentException e) {
            throw new ValidationException();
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

    private static double parseDouble(String value, double fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
