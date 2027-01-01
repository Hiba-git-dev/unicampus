package ma.unicampus.core.web.controller;

import jakarta.ejb.EJB;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.unicampus.core.api.dto.InscriptionDtos;
import ma.unicampus.core.service.CatalogueService;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.InscriptionService;
import ma.unicampus.core.service.InscriptionWizardBean;
import ma.unicampus.core.service.MetierException;
import ma.unicampus.core.service.ReferentielCache;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;

/**
 * Inscriptions pédagogiques (F-07) : liste par étudiant, assistant
 * multi-étapes, inscription directe, validation et liste d'attente.
 *
 * <p>L'assistant repose sur le bean {@code @Stateful} E1 : une instance par
 * session HTTP, obtenue par lookup JNDI et stockée en session, jamais
 * injectée dans le servlet partagé. Elle est retirée après validation.
 *
 * <p>Lecture : ADMIN, SCOLARITE, RESPONSABLE_FILIERE, ENSEIGNANT.
 * Écriture : ADMIN, SCOLARITE, RESPONSABLE_FILIERE (le forçage exige une
 * justification, contrôlée par le service). L'inscription de l'étudiant
 * pour lui-même attend l'identité Keycloak (E4, S-07).
 */
@WebServlet(name = "inscriptions", urlPatterns = {
        "/inscriptions",
        "/inscriptions/demarrer",
        "/inscriptions/filiere",
        "/inscriptions/semestre",
        "/inscriptions/module/ajouter",
        "/inscriptions/module/retirer",
        "/inscriptions/valider-wizard",
        "/inscriptions/inscrire",
        "/inscriptions/valider",
        "/inscriptions/liste-attente"
})
public class InscriptionsServlet extends HttpServlet {

    static final String[] READ_ROLES = {"ENSEIGNANT", "SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"};
    static final String[] WRITE_ROLES = {"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"};
    private static final String WIZARD_ATTRIBUTE = "ma.unicampus.core.web.WIZARD";
    private static final String FLASH_ATTRIBUTE = "ma.unicampus.core.web.FLASH";

    @EJB
    private InscriptionService inscriptionService;

    @EJB
    private EtudiantService etudiantService;

    @EJB
    private CatalogueService catalogueService;

    @EJB
    private ReferentielCache referentielCache;

    private Supplier<InscriptionWizardBean> wizardFactory = InscriptionsServlet::lookupWizard;

    public InscriptionsServlet() {
    }

    InscriptionsServlet(InscriptionService inscriptionService, EtudiantService etudiantService,
                        CatalogueService catalogueService, ReferentielCache referentielCache,
                        Supplier<InscriptionWizardBean> wizardFactory) {
        this.inscriptionService = inscriptionService;
        this.etudiantService = etudiantService;
        this.catalogueService = catalogueService;
        this.referentielCache = referentielCache;
        this.wizardFactory = wizardFactory;
    }

    private static InscriptionWizardBean lookupWizard() {
        try {
            return (InscriptionWizardBean) new InitialContext()
                    .lookup("java:module/InscriptionWizardBean");
        } catch (NamingException e) {
            throw new IllegalStateException("Assistant d'inscription indisponible.", e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.ciblePermise(request) || !CurrentUser.hasAnyRole(request, READ_ROLES)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        afficher(request, response, List.of());
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.ciblePermise(request) || !CurrentUser.hasAnyRole(request, WRITE_ROLES)) {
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
                case "/inscriptions/demarrer" -> {
                    InscriptionWizardBean wizard = wizardFactory.get();
                    wizard.demarrer(etudiantId);
                    request.getSession(true).setAttribute(WIZARD_ATTRIBUTE, wizard);
                    yield "inscriptions.flash.demarre";
                }
                case "/inscriptions/filiere" -> {
                    wizard(request).choisirFiliere(requiredLong(request, "filiereId"));
                    yield "inscriptions.flash.filiere";
                }
                case "/inscriptions/semestre" -> {
                    wizard(request).choisirSemestre(requiredLong(request, "semestreId"));
                    yield "inscriptions.flash.semestre";
                }
                case "/inscriptions/module/ajouter" -> {
                    wizard(request).ajouterModuleOptionnel(requiredLong(request, "moduleId"));
                    yield "inscriptions.flash.moduleAjoute";
                }
                case "/inscriptions/module/retirer" -> {
                    wizard(request).retirerModuleOptionnel(requiredLong(request, "moduleId"));
                    yield "inscriptions.flash.moduleRetire";
                }
                case "/inscriptions/valider-wizard" -> {
                    wizard(request).valider();
                    request.getSession(true).removeAttribute(WIZARD_ATTRIBUTE);
                    yield "inscriptions.flash.valide";
                }
                case "/inscriptions/inscrire" -> {
                    boolean forcee = request.getParameter("forceeParResponsable") != null;
                    inscriptionService.inscrire(new InscriptionDtos.InscriptionRequest(
                            etudiantId, requiredLong(request, "moduleId"), forcee,
                            blankToNull(request.getParameter("justificationForcage"))));
                    yield "inscriptions.flash.inscrit";
                }
                case "/inscriptions/valider" -> {
                    inscriptionService.validerInscription(
                            requiredLong(request, "inscriptionId"), Instant.now());
                    yield "inscriptions.flash.inscriptionValidee";
                }
                case "/inscriptions/liste-attente" -> {
                    inscriptionService.ajouterListeAttente(
                            etudiantId, requiredLong(request, "moduleId"), Instant.now());
                    yield "inscriptions.flash.listeAttente";
                }
                default -> null;
            };
            if (flash == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }
            request.getSession(true).setAttribute(FLASH_ATTRIBUTE, flash);
            response.sendRedirect(request.getContextPath() + "/inscriptions?etudiantId=" + etudiantId);
        } catch (ValidationException e) {
            afficher(request, response, List.of("inscriptions.error.form"));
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
        InscriptionWizardBean wizard = wizardOrNull(request);
        InscriptionDtos.WizardEtapeResponse etat = wizard == null ? null : wizard.etat();
        request.setAttribute("inscriptions", inscriptionService.listerParEtudiant(etudiantId));
        request.setAttribute("wizard", etat);
        request.setAttribute("filieres", referentielCache.getFilieresParId());
        request.setAttribute("semestres", etat == null || etat.filiereId() == null
                ? List.of() : catalogueService.listerSemestresParFiliere(etat.filiereId()));
        request.setAttribute("modules", etat == null || etat.semestreId() == null
                ? List.of() : catalogueService.listerModulesParSemestre(etat.semestreId()));
        request.setAttribute("canWrite", CurrentUser.hasAnyRole(request, WRITE_ROLES));
        request.setAttribute("errors", errors);
        request.setAttribute("flash", consumeFlash(request));
        request.getRequestDispatcher("/WEB-INF/views/inscriptions/inscriptions.jsp")
                .forward(request, response);
    }

    private InscriptionWizardBean wizard(HttpServletRequest request) {
        InscriptionWizardBean wizard = wizardOrNull(request);
        if (wizard == null) {
            throw new MetierException(MetierException.ErrorCode.BAD_REQUEST,
                    "L'assistant d'inscription n'est pas démarré.");
        }
        return wizard;
    }

    private InscriptionWizardBean wizardOrNull(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object wizard = session == null ? null : session.getAttribute(WIZARD_ATTRIBUTE);
        return wizard instanceof InscriptionWizardBean bean ? bean : null;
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
            case CONFLICT -> "inscriptions.error.conflict";
            case NOT_FOUND -> "inscriptions.error.notFound";
            case BAD_REQUEST -> "inscriptions.error.badRequest";
            case PAYLOAD_TOO_LARGE, UNSUPPORTED_MEDIA_TYPE -> "inscriptions.error.badRequest";
        };
    }

    private static final class ValidationException extends RuntimeException {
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

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
