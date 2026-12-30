package ma.unicampus.core.web.support;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Jeton CSRF de session (exigence S-09).
 *
 * <p>Un jeton aléatoire est créé par session HTTP, placé dans chaque
 * formulaire JSP via l'attribut de requête {@code csrfToken}, puis vérifié
 * par {@code CsrfFilter} sur toutes les requêtes POST de la couche web.
 * La comparaison est à temps constant pour ne pas fuiter le jeton par
 * mesure du temps de réponse.
 */
public final class CsrfTokenManager {

    public static final String SESSION_ATTRIBUTE = "ma.unicampus.core.web.CSRF_TOKEN";
    public static final String REQUEST_ATTRIBUTE = "csrfToken";
    public static final String FORM_PARAMETER = "_csrf";

    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfTokenManager() {
    }

    /** Retourne le jeton de la session, en le créant si nécessaire. */
    public static String token(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        Object existing = session.getAttribute(SESSION_ATTRIBUTE);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTRIBUTE, token);
        return token;
    }

    /** Vérifie le jeton soumis, sans créer de session si elle n'existe pas. */
    public static boolean isValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object expected = session.getAttribute(SESSION_ATTRIBUTE);
        String submitted = request.getParameter(FORM_PARAMETER);
        if (!(expected instanceof String expectedToken) || submitted == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expectedToken.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8));
    }
}
