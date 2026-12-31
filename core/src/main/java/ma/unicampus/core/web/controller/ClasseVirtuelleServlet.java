package ma.unicampus.core.web.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;

/** Page classe virtuelle F-28/F-29 ; le temps réel passe par le WebSocket. */
@WebServlet("/classe-virtuelle")
public class ClasseVirtuelleServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.hasAnyRole(request, "ADMIN", "ENSEIGNANT", "ETUDIANT")) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String seanceId = request.getParameter("seanceId");
        if (seanceId != null && !seanceId.isBlank()) {
            try {
                request.setAttribute("seanceId", Long.parseLong(seanceId.trim()));
            } catch (NumberFormatException e) {
                request.setAttribute("erreurSeance", true);
            }
        }
        request.setAttribute("username", CurrentUser.username(request));
        request.getRequestDispatcher("/WEB-INF/views/classe/classe-virtuelle.jsp")
                .forward(request, response);
    }
}
