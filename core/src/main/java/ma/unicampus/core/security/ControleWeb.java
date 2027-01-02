package ma.unicampus.core.security;

import jakarta.ejb.EJB;
import jakarta.ejb.EJBAccessException;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.domain.StatutInscription;

import java.io.IOException;

@WebFilter("/*")
public class ControleWeb implements Filter {
    @EJB Journal journal;
    @Inject Identite identite;
    @PersistenceContext(unitName = "corePU") EntityManager em;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chaine)
            throws IOException, ServletException {
        var req = (HttpServletRequest) request;
        var res = (HttpServletResponse) response;
        var route = req.getRequestURI().substring(req.getContextPath().length());
        try {
            if (req.getUserPrincipal() != null && !route.startsWith("/api/")) {
                var session = req.getSession(false);
                if (session != null) {
                    String nom = req.getUserPrincipal().getName();
                    Object ancien = session.getAttribute("campus.principal");
                    if (ancien != null && !nom.equals(ancien)) {
                        session.invalidate();
                        res.sendError(403);
                        return;
                    }
                    session.setAttribute("campus.principal", nom);
                }
            }
            if (identite.est("ETUDIANT")) req.setAttribute("monEtudiantId", identite.etudiant());
            if (identite.est("SERVICE")) {
                Refus.exiger("GET".equals(req.getMethod()) && route.matches("/api/v1/etudiants/[0-9]+"));
            }
            if (route.startsWith("/ws/classe/")) Refus.exiger(classe(route));
            chaine.doFilter(request, response);
        } catch (Refus | EJBAccessException e) {
            res.sendError(403);
        } finally {
            if (res.getStatus() == 403) journal.ajouter(req.getMethod(), route, "REFUS");
        }
    }

    private boolean classe(String route) {
        if (!route.matches("/ws/classe/[0-9]{1,18}")) return false;
        Long id = Long.valueOf(route.substring(route.lastIndexOf('/') + 1));
        if (identite.est("ENSEIGNANT")) {
            return em.createQuery("select count(s) from Seance s where s.id = :s and s.enseignant.id = :prof",
                    Long.class).setParameter("s", id).setParameter("prof", identite.enseignant()).getSingleResult() == 1;
        }
        return identite.est("ETUDIANT") && em.createQuery("""
                select count(i) from InscriptionPedagogique i, Seance s
                where s.id = :s and s.module = i.module and i.etudiant.id = :e and i.statut = :statut
                """, Long.class).setParameter("s", id).setParameter("e", identite.etudiant())
                .setParameter("statut", StatutInscription.VALIDEE).getSingleResult() > 0;
    }
}
