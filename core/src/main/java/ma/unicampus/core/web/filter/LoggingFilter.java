package ma.unicampus.core.web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.support.CurrentUser;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Journalisation des requêtes web : méthode, chemin, statut, durée et
 * utilisateur. La chaîne de requête n'est jamais journalisée, car elle peut
 * contenir des données personnelles ou des jetons.
 */
public class LoggingFilter implements Filter {

    private static final Logger LOG = Logger.getLogger(LoggingFilter.class.getName());

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (!(request instanceof HttpServletRequest httpRequest)
                || !(response instanceof HttpServletResponse httpResponse)) {
            chain.doFilter(request, response);
            return;
        }
        long startNanos = System.nanoTime();
        try {
            chain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - startNanos) / 1_000_000;
            String user = CurrentUser.username(httpRequest);
            Metriques.compter(httpResponse.getStatus(), durationMs);
            LOG.log(Level.INFO, jakarta.json.Json.createObjectBuilder()
                    .add("method", httpRequest.getMethod()).add("status", httpResponse.getStatus())
                    .add("durationMs", durationMs).add("user", user == null ? "anonymous" : user)
                    .add("correlationId", String.valueOf(httpRequest.getHeader("X-Correlation-Id")))
                    .build().toString());
        }
    }
}
