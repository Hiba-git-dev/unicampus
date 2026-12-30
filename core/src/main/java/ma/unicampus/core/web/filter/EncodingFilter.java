package ma.unicampus.core.web.filter;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Force l'encodage UTF-8 en entrée et en sortie.
 *
 * <p>Premier filtre de la chaîne (voir {@code web.xml}) : les paramètres de
 * formulaire contenant des accents doivent être décodés avant tout autre
 * traitement.
 */
public class EncodingFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        if (request instanceof HttpServletRequest httpRequest
                && httpRequest.getCharacterEncoding() == null) {
            httpRequest.setCharacterEncoding(StandardCharsets.UTF_8.name());
        }
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        if (response instanceof HttpServletResponse httpResponse
                && httpResponse.getContentType() == null) {
            httpResponse.setContentType("text/html;charset=UTF-8");
        }
        chain.doFilter(request, response);
    }
}
