package ma.unicampus.core.web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * En-têtes de sécurité HTTP (exigence S-12).
 *
 * <p>La politique CSP n'autorise que les ressources de même origine, plus
 * les connexions WebSocket de même origine nécessaires à la classe
 * virtuelle (F-28/F-29) et aux notifications (F-26). Aucun script ni style
 * en ligne : le JavaScript et le CSS vivent dans {@code assets/}.
 */
public class SecurityHeadersFilter implements Filter {

    static final String CONTENT_SECURITY_POLICY =
            "default-src 'self'; "
                    + "script-src 'self'; "
                    + "style-src 'self'; "
                    + "img-src 'self' data:; "
                    + "font-src 'self'; "
                    + "connect-src 'self' ws: wss:; "
                    + "frame-ancestors 'none'; "
                    + "base-uri 'self'; "
                    // La déconnexion POST redirige vers le seul realm de démonstration.
                    + "form-action 'self' http://localhost:8180/realms/unicampus/protocol/openid-connect/logout";

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (response instanceof HttpServletResponse httpResponse) {
            httpResponse.setHeader("Content-Security-Policy", CONTENT_SECURITY_POLICY);
            httpResponse.setHeader("X-Content-Type-Options", "nosniff");
            httpResponse.setHeader("X-Frame-Options", "DENY");
            httpResponse.setHeader("Referrer-Policy", "same-origin");
            httpResponse.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
            httpResponse.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains");
        }
        chain.doFilter(request, response);
    }
}
