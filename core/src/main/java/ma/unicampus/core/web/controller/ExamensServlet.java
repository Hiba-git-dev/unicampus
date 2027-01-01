package ma.unicampus.core.web.controller;

import jakarta.ejb.EJB;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.unicampus.core.api.dto.ExamenDtos;
import ma.unicampus.core.domain.SessionExamen;
import ma.unicampus.core.service.DeliberationService;
import ma.unicampus.core.service.DocumentPdfService;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.ExamenService;
import ma.unicampus.core.service.MetierException;
import ma.unicampus.core.service.NoteService;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Examens, notes, délibération et documents PDF (F-11 à F-14).
 *
 * <p>Examens : lecture authentifiée, planification ADMIN, SCOLARITE,
 * RESPONSABLE_FILIERE. Notes : lecture ADMIN, SCOLARITE,
 * RESPONSABLE_FILIERE, ENSEIGNANT ; saisie ENSEIGNANT, RESPONSABLE_FILIERE,
 * ADMIN ; délibération RESPONSABLE_FILIERE, ADMIN. Contrôles côté serveur
 * (S-06). L'accès de l'étudiant à ses notes attend Keycloak (E4, S-07).
 */
@WebServlet(name = "examens", urlPatterns = {
        "/examens",
        "/examens/planifier",
        "/notes",
        "/notes/saisir",
        "/notes/deliberer",
        "/notes/releve",
        "/notes/attestation"
})
public class ExamensServlet extends HttpServlet {

    static final String[] EXAM_WRITE_ROLES = {"ADMIN", "SCOLARITE", "RESPONSABLE_FILIERE"};
    static final String[] NOTE_READ_ROLES = {"ADMIN", "SCOLARITE", "RESPONSABLE_FILIERE", "ENSEIGNANT"};
    static final String[] NOTE_WRITE_ROLES = {"ADMIN", "RESPONSABLE_FILIERE", "ENSEIGNANT"};
    static final String[] DELIBERATION_ROLES = {"ADMIN", "RESPONSABLE_FILIERE"};
    private static final String FLASH_ATTRIBUTE = "ma.unicampus.core.web.FLASH";
    private static final String DELIBERATION_ATTRIBUTE = "ma.unicampus.core.web.DELIBERATION";

    @EJB
    private ExamenService examenService;

    @EJB
    private NoteService noteService;

    @EJB
    private DeliberationService deliberationService;

    @EJB
    private DocumentPdfService documentPdfService;

    @EJB
    private EtudiantService etudiantService;

    @EJB
    private ReferentielCache referentielCache;

    public ExamensServlet() {
    }

    ExamensServlet(ExamenService examenService, NoteService noteService,
                   DeliberationService deliberationService, DocumentPdfService documentPdfService,
                   EtudiantService etudiantService, ReferentielCache referentielCache) {
        this.examenService = examenService;
        this.noteService = noteService;
        this.deliberationService = deliberationService;
        this.documentPdfService = documentPdfService;
        this.etudiantService = etudiantService;
        this.referentielCache = referentielCache;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        if (path.startsWith("/notes")) {
            if (!CurrentUser.hasAnyRole(request, NOTE_READ_ROLES)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            if ("/notes/releve".equals(path) || "/notes/attestation".equals(path)) {
                telechargerPdf(request, response, "/notes/releve".equals(path));
                return;
            }
            afficherNotes(request, response, List.of());
        } else {
            if (request.getUserPrincipal() == null) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            afficherExamens(request, response, List.of());
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getServletPath();
        String[] roles = switch (path) {
            case "/examens/planifier" -> EXAM_WRITE_ROLES;
            case "/notes/deliberer" -> DELIBERATION_ROLES;
            default -> NOTE_WRITE_ROLES;
        };
        if (!CurrentUser.hasAnyRole(request, roles)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            String flash = switch (path) {
                case "/examens/planifier" -> {
                    examenService.planifier(new ExamenDtos.ExamenRequest(
                            requiredLong(request, "moduleId"),
                            requiredEnum(request, "session"),
                            requiredLong(request, "salleId"),
                            requiredLong(request, "surveillantId"),
                            requiredDateTime(request, "dateDebut"),
                            requiredDateTime(request, "dateFin")));
                    yield "examens.flash.planifie";
                }
                case "/notes/saisir" -> {
                    noteService.saisir(new ExamenDtos.NoteRequest(
                            requiredLong(request, "etudiantId"),
                            requiredLong(request, "moduleId"),
                            requiredEnum(request, "session"),
                            noteValue(request),
                            parseLong(request.getParameter("enseignantId"))));
                    yield "notes.flash.saisie";
                }
                case "/notes/deliberer" -> {
                    ExamenDtos.DeliberationResponse deliberation = deliberationService.deliberer(
                            requiredLong(request, "etudiantId"),
                            requiredLong(request, "semestreId"));
                    request.getSession(true).setAttribute(DELIBERATION_ATTRIBUTE, deliberation);
                    yield "notes.flash.deliberation";
                }
                default -> null;
            };
            if (flash == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.getSession(true).setAttribute(FLASH_ATTRIBUTE, flash);
            String target = path.startsWith("/examens")
                    ? "/examens?moduleId=" + request.getParameter("moduleId")
                    : "/notes?etudiantId=" + request.getParameter("etudiantId")
                            + "&semestreId=" + request.getParameter("semestreId");
            response.sendRedirect(request.getContextPath() + target);
        } catch (ValidationException e) {
            if (path.startsWith("/examens")) {
                afficherExamens(request, response, List.of("examens.error.form"));
            } else {
                afficherNotes(request, response, List.of("examens.error.form"));
            }
        } catch (MetierException e) {
            if (path.startsWith("/examens")) {
                afficherExamens(request, response, List.of(errorKey(e)));
            } else {
                afficherNotes(request, response, List.of(errorKey(e)));
            }
        }
    }

    private void afficherExamens(HttpServletRequest request, HttpServletResponse response,
                                 List<String> errors) throws ServletException, IOException {
        Long moduleId = parseLong(request.getParameter("moduleId"));
        request.setAttribute("moduleId", moduleId);
        request.setAttribute("examens", moduleId == null
                ? List.of() : examenService.listerParModule(moduleId));
        request.setAttribute("salles", referentielCache.getSallesParId());
        request.setAttribute("sessions", SessionExamen.values());
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, EXAM_WRITE_ROLES));
        request.setAttribute("errors", errors);
        request.setAttribute("flash", consumeFlash(request));
        request.getRequestDispatcher("/WEB-INF/views/examens/examens.jsp").forward(request, response);
    }

    private void afficherNotes(HttpServletRequest request, HttpServletResponse response,
                               List<String> errors) throws ServletException, IOException {
        Long etudiantId = parseLong(request.getParameter("etudiantId"));
        Long semestreId = parseLong(request.getParameter("semestreId"));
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
        HttpSession session = request.getSession(false);
        Object deliberation = session == null ? null : session.getAttribute(DELIBERATION_ATTRIBUTE);
        request.setAttribute("semestreId", semestreId);
        request.setAttribute("notes", semestreId == null
                ? List.of() : noteService.listerParEtudiantEtSemestre(etudiantId, semestreId));
        request.setAttribute("deliberation", deliberation);
        request.setAttribute("sessions", SessionExamen.values());
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, NOTE_WRITE_ROLES));
        request.setAttribute("canDeliberate", CurrentUser.hasAnyRole(request, DELIBERATION_ROLES));
        request.setAttribute("errors", errors);
        request.setAttribute("flash", consumeFlash(request));
        request.getRequestDispatcher("/WEB-INF/views/examens/notes.jsp").forward(request, response);
    }

    private void telechargerPdf(HttpServletRequest request, HttpServletResponse response, boolean releve)
            throws IOException {
        Long etudiantId = parseLong(request.getParameter("etudiantId"));
        if (etudiantId == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        byte[] pdf;
        String nom;
        try {
            if (releve) {
                Long semestreId = parseLong(request.getParameter("semestreId"));
                if (semestreId == null) {
                    response.sendError(HttpServletResponse.SC_NOT_FOUND);
                    return;
                }
                ExamenDtos.DeliberationResponse deliberation =
                        deliberationService.deliberer(etudiantId, semestreId);
                pdf = documentPdfService.genererReleveNotes(etudiantId, deliberation);
                nom = "releve-notes-" + etudiantId + ".pdf";
            } else {
                pdf = documentPdfService.genererAttestationScolarite(etudiantId);
                nom = "attestation-scolarite-" + etudiantId + ".pdf";
            }
        } catch (MetierException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType("application/pdf");
        response.setContentLength(pdf.length);
        response.setHeader("Content-Disposition", "attachment; filename=\"" + nom + "\"");
        try (ServletOutputStream out = response.getOutputStream()) {
            out.write(pdf);
        }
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
            case CONFLICT -> "examens.error.conflict";
            case NOT_FOUND -> "examens.error.notFound";
            case BAD_REQUEST -> "examens.error.badRequest";
            case PAYLOAD_TOO_LARGE, UNSUPPORTED_MEDIA_TYPE -> "examens.error.badRequest";
        };
    }

    private static final class ValidationException extends RuntimeException {
    }

    private static double noteValue(HttpServletRequest request) {
        String value = request.getParameter("valeur");
        if (value == null || value.isBlank()) {
            throw new ValidationException();
        }
        try {
            double note = Double.parseDouble(value.trim().replace(',', '.'));
            if (note < 0 || note > 20) {
                throw new ValidationException();
            }
            return note;
        } catch (NumberFormatException e) {
            throw new ValidationException();
        }
    }

    private static SessionExamen requiredEnum(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        if (value == null || value.isBlank()) {
            throw new ValidationException();
        }
        try {
            return SessionExamen.valueOf(value.trim());
        } catch (IllegalArgumentException e) {
            throw new ValidationException();
        }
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

    private static Long requiredLong(HttpServletRequest request, String name) {
        Long value = parseLong(request.getParameter(name));
        if (value == null) {
            throw new ValidationException();
        }
        return value;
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
}
