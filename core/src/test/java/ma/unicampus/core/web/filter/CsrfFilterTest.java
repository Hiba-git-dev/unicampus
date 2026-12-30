package ma.unicampus.core.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import ma.unicampus.core.web.support.CsrfTokenManager;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CsrfFilterTest {

    private final CsrfFilter filter = new CsrfFilter();

    @Test
    void postSansJetonValideDonne403() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getContextPath()).thenReturn("/core");
        when(request.getRequestURI()).thenReturn("/core/etudiants");
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(null);

        filter.doFilter(request, response, chain);

        verify(response).sendError(HttpServletResponse.SC_FORBIDDEN);
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    void postAvecJetonValidePasse() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getContextPath()).thenReturn("/core");
        when(request.getRequestURI()).thenReturn("/core/etudiants");
        when(request.getMethod()).thenReturn("POST");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(CsrfTokenManager.SESSION_ATTRIBUTE)).thenReturn("jeton");
        when(request.getParameter(CsrfTokenManager.FORM_PARAMETER)).thenReturn("jeton");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).sendError(HttpServletResponse.SC_FORBIDDEN);
    }

    @Test
    void getExposeLeJetonAuxJsp() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getContextPath()).thenReturn("/core");
        when(request.getRequestURI()).thenReturn("/core/accueil");
        when(request.getMethod()).thenReturn("GET");
        when(request.getSession(true)).thenReturn(session);
        when(session.getAttribute(CsrfTokenManager.SESSION_ATTRIBUTE)).thenReturn("jeton");

        filter.doFilter(request, response, chain);

        verify(request).setAttribute(eq(CsrfTokenManager.REQUEST_ATTRIBUTE), anyString());
        verify(chain).doFilter(request, response);
    }

    @Test
    void apiRestEstExclueDuControleCsrf() throws Exception {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        FilterChain chain = mock(FilterChain.class);
        when(request.getContextPath()).thenReturn("/core");
        when(request.getRequestURI()).thenReturn("/core/api/v1/etudiants");
        when(request.getMethod()).thenReturn("POST");

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).sendError(HttpServletResponse.SC_FORBIDDEN);
    }
}
