package ma.unicampus.core.web.listener;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.time.Instant;
import java.util.logging.Logger;

/**
 * Listener d'application (exigence Servlet de la section 7) : trace le
 * démarrage et l'arrêt de la couche web et expose l'instant de démarrage
 * au contexte, utile pour le tableau de bord et le diagnostic.
 */
@WebListener
public class AppContextListener implements ServletContextListener {

    public static final String STARTED_AT_ATTRIBUTE = "ma.unicampus.core.web.STARTED_AT";

    private static final Logger LOG = Logger.getLogger(AppContextListener.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent event) {
        Instant startedAt = Instant.now();
        event.getServletContext().setAttribute(STARTED_AT_ATTRIBUTE, startedAt);
        LOG.info(() -> "UniCampus web layer started at " + startedAt);
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        LOG.info("UniCampus web layer stopped");
    }
}
