package ma.unicampus.core.web.controller;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.EtudiantSearchCriteria;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Pages étudiants de la couche web (F-01 gestion, F-05 recherche).
 *
 * <p>Contrôleur MVC : il lit les paramètres HTTP, contrôle les rôles côté
 * serveur (S-06), appelle le service EJB du bloc E1 et transfère vers les
 * JSP. Aucune entité JPA n'est exposée aux vues, uniquement des DTO.
 *
 * <p>Lecture : ADMIN, SCOLARITE, RESPONSABLE_FILIERE, ENSEIGNANT.
 * Écriture (création, modification, archivage) : ADMIN, SCOLARITE.
 */
@WebServlet(name = "etudiants", urlPatterns = {
        "/etudiants",
        "/etudiants/detail",
        "/etudiants/nouveau",
        "/etudiants/modifier",
        "/etudiants/archiver"
})
public class EtudiantsServlet extends HttpServlet {

    static final String[] READ_ROLES = {"ADMIN", "SCOLARITE", "RESPONSABLE_FILIERE", "ENSEIGNANT"};
    static final String[] WRITE_ROLES = {"ADMIN", "SCOLARITE"};
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String FLASH_ATTRIBUTE = "ma.unicampus.core.web.FLASH";

    @EJB
    private EtudiantService etudiantService;

    @EJB
    private ReferentielCache referentielCache;

    public EtudiantsServlet() {
    }

    EtudiantsServlet(EtudiantService etudiantService, ReferentielCache referentielCache) {
        this.etudiantService = etudiantService;
        this.referentielCache = referentielCache;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, READ_ROLES)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        switch (request.getServletPath()) {
            case "/etudiants/detail" -> detail(request, response);
            case "/etudiants/nouveau" -> formulaire(request, response, null, new EtudiantRequest());
            case "/etudiants/modifier" -> modifierFormulaire(request, response);
            default -> liste(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, WRITE_ROLES)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        switch (request.getServletPath()) {
            case "/etudiants/nouveau" -> enregistrer(request, response, null);
            case "/etudiants/modifier" -> enregistrer(request, response, parseId(request));
            case "/etudiants/archiver" -> archiver(request, response);
            default -> response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void liste(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        EtudiantSearchCriteria criteria = parseCriteria(request);
        request.setAttribute("page", etudiantService.rechercher(criteria));
        request.setAttribute("criteria", criteria);
        request.setAttribute("filieres", referentielCache.getFilieresParId());
        request.setAttribute("statuts", EtudiantSearchCriteria.StatutEtudiant.values());
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, WRITE_ROLES));
        request.setAttribute("flash", consumeFlash(request));
        forward(request, response, "/WEB-INF/views/etudiants/liste.jsp");
    }

    private void detail(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long id = parseId(request);
        if (id == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            request.setAttribute("etudiant", etudiantService.trouverParId(id));
        } catch (EtudiantService.EtudiantServiceException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, WRITE_ROLES));
        request.setAttribute("flash", consumeFlash(request));
        forward(request, response, "/WEB-INF/views/etudiants/detail.jsp");
    }

    private void modifierFormulaire(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        Long id = parseId(request);
        if (id == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            EtudiantResponse etudiant = etudiantService.trouverParId(id);
            formulaire(request, response, id, versRequest(etudiant));
        } catch (EtudiantService.EtudiantServiceException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void formulaire(HttpServletRequest request, HttpServletResponse response,
                            Long id, EtudiantRequest form)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, WRITE_ROLES)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setAttribute("etudiantId", id);
        request.setAttribute("form", form);
        request.setAttribute("filieres", referentielCache.getFilieresParId());
        forward(request, response, "/WEB-INF/views/etudiants/formulaire.jsp");
    }

    private void enregistrer(HttpServletRequest request, HttpServletResponse response, Long id)
            throws ServletException, IOException {
        if ("/etudiants/modifier".equals(request.getServletPath()) && id == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        EtudiantRequest form = parseForm(request);
        List<String> errors = validate(form, request.getParameter("dateNaissance"));
        if (!errors.isEmpty()) {
            request.setAttribute("errors", errors);
            formulaire(request, response, id, form);
            return;
        }
        try {
            EtudiantResponse saved = id == null
                    ? etudiantService.creer(form)
                    : etudiantService.modifier(id, form);
            flash(request, id == null ? "students.flash.created" : "students.flash.updated");
            response.sendRedirect(request.getContextPath() + "/etudiants/detail?id=" + saved.getId());
        } catch (EtudiantService.EtudiantServiceException e) {
            request.setAttribute("errors", List.of(errorKey(e)));
            formulaire(request, response, id, form);
        }
    }

    private void archiver(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        Long id = parseId(request);
        if (id == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        try {
            etudiantService.archiver(id);
            flash(request, "students.flash.archived");
            response.sendRedirect(request.getContextPath() + "/etudiants/detail?id=" + id);
        } catch (EtudiantService.EtudiantServiceException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    static EtudiantSearchCriteria parseCriteria(HttpServletRequest request) {
        EtudiantSearchCriteria criteria = new EtudiantSearchCriteria();
        criteria.setNom(blankToNull(request.getParameter("nom")));
        criteria.setCne(blankToNull(request.getParameter("cne")));
        criteria.setPromotion(blankToNull(request.getParameter("promotion")));
        criteria.setFiliereId(parseLong(request.getParameter("filiereId")));
        String statut = request.getParameter("statut");
        if (statut != null && !statut.isBlank()) {
            try {
                criteria.setStatut(EtudiantSearchCriteria.StatutEtudiant.valueOf(statut));
            } catch (IllegalArgumentException ignored) {
                criteria.setStatut(null);
            }
        }
        criteria.setPage(Math.max(0, parseInt(request.getParameter("page"), 0)));
        criteria.setSize(parseInt(request.getParameter("size"), EtudiantSearchCriteria.DEFAULT_SIZE));
        return criteria;
    }

    static EtudiantRequest parseForm(HttpServletRequest request) {
        EtudiantRequest form = new EtudiantRequest();
        form.setNom(trim(request.getParameter("nom")));
        form.setPrenom(trim(request.getParameter("prenom")));
        form.setCin(trim(request.getParameter("cin")));
        form.setEmail(trim(request.getParameter("email")));
        form.setTelephone(blankToNull(request.getParameter("telephone")));
        form.setCne(trim(request.getParameter("cne")));
        form.setFiliereId(parseLong(request.getParameter("filiereId")));
        form.setBoursier(request.getParameter("boursier") != null);
        String date = blankToNull(request.getParameter("dateNaissance"));
        if (date != null) {
            try {
                form.setDateNaissance(LocalDate.parse(date));
            } catch (DateTimeParseException ignored) {
                form.setDateNaissance(null);
            }
        }
        return form;
    }

    static List<String> validate(EtudiantRequest form, String rawDate) {
        List<String> errors = new ArrayList<>();
        if (isBlank(form.getNom())) {
            errors.add("students.error.nom");
        }
        if (isBlank(form.getPrenom())) {
            errors.add("students.error.prenom");
        }
        if (isBlank(form.getCin())) {
            errors.add("students.error.cin");
        }
        if (isBlank(form.getCne())) {
            errors.add("students.error.cne");
        }
        if (isBlank(form.getEmail()) || !EMAIL.matcher(form.getEmail()).matches()) {
            errors.add("students.error.email");
        }
        if (form.getFiliereId() == null) {
            errors.add("students.error.filiere");
        }
        if (rawDate != null && !rawDate.isBlank() && form.getDateNaissance() == null) {
            errors.add("students.error.dateNaissance");
        }
        if (form.getDateNaissance() != null && !form.getDateNaissance().isBefore(LocalDate.now())) {
            errors.add("students.error.dateNaissance");
        }
        return errors;
    }

    private static String errorKey(EtudiantService.EtudiantServiceException e) {
        return switch (e.getErrorType()) {
            case CONFLICT -> "students.error.conflict";
            case INVALID_FILIERE -> "students.error.filiere";
            case NOT_FOUND -> "students.error.notFound";
        };
    }

    private static EtudiantRequest versRequest(EtudiantResponse etudiant) {
        EtudiantRequest form = new EtudiantRequest();
        form.setNom(etudiant.getNom());
        form.setPrenom(etudiant.getPrenom());
        form.setDateNaissance(etudiant.getDateNaissance());
        form.setCin(etudiant.getCin());
        form.setEmail(etudiant.getEmail());
        form.setTelephone(etudiant.getTelephone());
        form.setCne(etudiant.getCne());
        form.setFiliereId(etudiant.getFiliereId());
        form.setBoursier(etudiant.isBoursier());
        return form;
    }

    private void forward(HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.getRequestDispatcher(view).forward(request, response);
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

    private static Long parseId(HttpServletRequest request) {
        return parseLong(request.getParameter("id"));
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
