package ma.unicampus.commun;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/** D-14 : reprend l'identifiant envoyé par le Gateway, ou en crée un, et l'ajoute à chaque log. */
@Order(Ordered.HIGHEST_PRECEDENCE)
public class CorrelationFilter extends OncePerRequestFilter {

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(CorrelationFilter.class);
    public static final String ENTETE = "X-Correlation-Id";

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
            throws ServletException, IOException {
        String id = requete.getHeader(ENTETE);
        // Valeur venue de l'extérieur : format strict pour ne pas polluer les logs.
        if (id == null || !id.matches("[A-Za-z0-9-]{1,64}")) {
            id = UUID.randomUUID().toString();
        }
        reponse.setHeader(ENTETE, id);
        MDC.put("correlationId", id);
        try {
            suite.doFilter(requete, reponse);
        } finally {
            if (!requete.getRequestURI().startsWith("/actuator/")) {
                LOG.info("{} {}", requete.getMethod(), reponse.getStatus());
            }
            MDC.remove("correlationId");
        }
    }
}
