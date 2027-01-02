package ma.unicampus.core.web.controller;

import jakarta.ejb.EJB;
import jakarta.inject.Inject;
import jakarta.json.bind.JsonbBuilder;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.security.Administration;
import ma.unicampus.core.security.Journal;
import ma.unicampus.core.service.MetierException;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@WebServlet({"/administration", "/administration/export", "/delegations", "/deconnexion"})
public class SecuriteServlet extends HttpServlet {
    private static final int TAILLE_PAGE = 50;
    @EJB Administration administration;
    @EJB Journal journal;
    @Inject Clock horloge;

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res)
            throws ServletException, IOException {
        res.setHeader("Cache-Control", "no-store");
        if ("/delegations".equals(req.getServletPath())) {
            if (!req.isUserInRole("ENSEIGNANT")) { res.sendError(403); return; }
            req.setAttribute("debut", LocalDate.now(horloge).toString());
        } else {
            if (!req.isUserInRole("ADMIN")) { res.sendError(403); return; }
            var filtre = new Journal.Filtre(req.getParameter("acteur"), req.getParameter("action"),
                    req.getParameter("resultat"));
            boolean export = "/administration/export".equals(req.getServletPath());
            String avant = req.getParameter("avant");
            if (avant != null && !avant.matches("[0-9]{1,18}")) { res.sendError(400); return; }
            var lignes = journal.lire(avant == null ? Long.MAX_VALUE : Long.parseLong(avant), export ? 1000 : TAILLE_PAGE, filtre);
            if (export) {
                res.setContentType("application/json;charset=UTF-8");
                res.setHeader("Content-Disposition", "attachment; filename=audit.json");
                try (var json = JsonbBuilder.create()) {
                    json.toJson(lignes, res.getWriter());
                } catch (Exception e) {
                    throw new ServletException("Export impossible", e);
                }
                return;
            }
            req.setAttribute("lignes", lignes);
            if (lignes.size() == TAILLE_PAGE) req.setAttribute("avant", lignes.getLast().id());
            req.setAttribute("sites", administration.etablissements());
            req.setAttribute("filieres", administration.filieres());
        }
        req.getRequestDispatcher("/WEB-INF/views/securite.jsp").forward(req, res);
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res)
            throws IOException, ServletException {
        if ("/deconnexion".equals(req.getServletPath())) {
            req.getSession().invalidate();
            req.logout();
            res.setStatus(303);
            res.setHeader("Location", "http://localhost:8180/realms/unicampus/protocol/openid-connect/logout"
                    + "?client_id=unicampus-web&post_logout_redirect_uri=https%3A%2F%2Flocalhost%3A8443%2Fcore%2F");
            return;
        }
        try {
            if ("/delegations".equals(req.getServletPath())) {
                if (!req.isUserInRole("ENSEIGNANT")) { res.sendError(403); return; }
                administration.deleguer(new Administration.Delegation(
                        Long.valueOf(champ(req, "moduleId")), Long.valueOf(champ(req, "delegueId")),
                        LocalDate.parse(champ(req, "debut")), Integer.parseInt(champ(req, "jours"))));
            } else {
                if (!req.isUserInRole("ADMIN")) { res.sendError(403); return; }
                String code = champ(req, "code");
                String nom = champ(req, "nom");
                if (code.length() > 32 || nom.length() > 150) throw new IllegalArgumentException();
                String id = req.getParameter("id");
                Long cible = id == null || id.isBlank() ? null : Long.valueOf(id);
                if ("site".equals(req.getParameter("type"))) administration.etablissement(cible, code, nom);
                else administration.enregistrerFiliere(cible, new Administration.Donnees(
                        code, nom, Long.valueOf(champ(req, "etablissementId"))));
            }
            res.setStatus(303);
            res.setHeader("Location", req.getContextPath() + req.getServletPath() + "?ok=1");
        } catch (MetierException | IllegalArgumentException | DateTimeParseException e) {
            res.setStatus(400);
            req.setAttribute("erreurSaisie", true);
            doGet(req, res);
        }
    }

    private static String champ(HttpServletRequest req, String nom) {
        String texte = req.getParameter(nom);
        if (texte == null || texte.isBlank()) throw new IllegalArgumentException();
        return texte.strip();
    }
}
