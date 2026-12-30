package ma.unicampus.core.web.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.unicampus.core.web.filter.LocaleFilter;

import java.io.IOException;
import java.util.Locale;

/**
 * Bascule de langue FR/EN (i18n, section 7 du cahier des charges).
 *
 * <p>Le choix est conservé en session et lu par {@code LocaleFilter}.
 * La redirection de retour n'accepte que des chemins locaux, pour éviter
 * les redirections ouvertes vers un site tiers.
 */
@WebServlet(name = "langue", urlPatterns = "/langue")
public class LangueServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String lang = request.getParameter("lang");
        if (lang != null && LocaleFilter.SUPPORTED_LANGUAGES.contains(lang)) {
            request.getSession(true).setAttribute(
                    LocaleFilter.SESSION_ATTRIBUTE, Locale.forLanguageTag(lang));
        }
        String redirect = request.getParameter("redirect");
        String target = isLocalPath(redirect) ? redirect : "/accueil";
        response.sendRedirect(request.getContextPath() + target);
    }

    static boolean isLocalPath(String path) {
        return path != null
                && path.startsWith("/")
                && !path.startsWith("//")
                && !path.contains("\\")
                && !path.contains("://")
                && !path.startsWith("/WEB-INF/");
    }
}
