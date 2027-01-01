package ma.unicampus.core.web.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;

/** Page notifications F-26 ; le temps réel passe par le WebSocket. */
@WebServlet("/notifications")
public class NotificationsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (!CurrentUser.isAuthenticated(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        request.setAttribute("username", CurrentUser.username(request));
        request.getRequestDispatcher("/WEB-INF/views/notifications/notifications.jsp")
                .forward(request, response);
    }
}
