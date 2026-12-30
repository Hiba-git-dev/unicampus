package ma.unicampus.core.web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

/**
 * Détermine la langue d'affichage (i18n FR/EN, section 7 du cahier des charges).
 *
 * <p>Priorité : choix explicite conservé en session par
 * {@code LangueServlet}, sinon langue du navigateur si elle est supportée,
 * sinon français. La locale retenue est exposée aux JSP sous l'attribut de
 * requête {@code locale}, consommé par {@code fmt:setLocale}.
 */
public class LocaleFilter implements Filter {

    public static final String SESSION_ATTRIBUTE = "ma.unicampus.core.web.LOCALE";
    public static final String REQUEST_ATTRIBUTE = "locale";
    public static final Locale DEFAULT_LOCALE = Locale.FRENCH;
    public static final Set<String> SUPPORTED_LANGUAGES = Set.of("fr", "en");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest httpRequest) {
            httpRequest.setAttribute(REQUEST_ATTRIBUTE, resolveLocale(httpRequest));
        }
        chain.doFilter(request, response);
    }

    static Locale resolveLocale(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null
                && session.getAttribute(SESSION_ATTRIBUTE) instanceof Locale sessionLocale
                && SUPPORTED_LANGUAGES.contains(sessionLocale.getLanguage())) {
            return sessionLocale;
        }
        Locale browserLocale = request.getLocale();
        if (browserLocale != null && SUPPORTED_LANGUAGES.contains(browserLocale.getLanguage())) {
            return Locale.forLanguageTag(browserLocale.getLanguage());
        }
        return DEFAULT_LOCALE;
    }
}
