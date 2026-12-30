package ma.unicampus.core.web.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;

/**
 * Page d'accueil de la couche web.
 *
 * <p>Contrôleur MVC : il prépare les données d'affichage (utilisateur
 * courant, rôles) puis transfère vers la JSP. Aucune logique métier ici,
 * elle reste dans les services EJB du bloc E1.
 */
@WebServlet(name = "accueil", urlPatterns = {"", "/accueil"})
public class AccueilServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("authenticated", CurrentUser.isAuthenticated(request));
        request.setAttribute("username", CurrentUser.username(request));
        request.setAttribute("roles", CurrentUser.roles(request));
        request.getRequestDispatcher("/WEB-INF/views/accueil.jsp").forward(request, response);
    }
}
