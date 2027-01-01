package ma.unicampus.core.web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.support.CsrfTokenManager;

import java.io.IOException;

/**
 * Protection CSRF des formulaires JSP (exigence S-09).
 *
 * <p>Sur les requêtes GET de la couche web, le jeton de session est exposé
 * aux JSP sous l'attribut {@code csrfToken}. Sur les POST, le jeton soumis
 * est vérifié ; un jeton absent ou faux donne un 403.
 *
 * <p>L'API REST {@code /api/v1} est exclue : elle n'utilise pas de session
 * navigateur et sera protégée par jeton Keycloak (bloc E4). Les endpoints
 * WebSocket {@code /ws/*} sont également exclus, leur authentification est
 * vérifiée à la poignée de main.
 */
public class CsrfFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)
                || isExcluded(httpRequest)) {
            chain.doFilter(request, response);
            return;
        }
        if ("POST".equalsIgnoreCase(httpRequest.getMethod())) {
            if (!CsrfTokenManager.isValid(httpRequest)) {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
        } else {
            httpRequest.setAttribute(
                    CsrfTokenManager.REQUEST_ATTRIBUTE, CsrfTokenManager.token(httpRequest));
        }
        chain.doFilter(request, response);
    }

    private boolean isExcluded(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return path.startsWith("/api/") || path.startsWith("/ws/") || path.startsWith("/assets/");
    }
}
