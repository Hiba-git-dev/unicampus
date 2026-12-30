package ma.unicampus.core.web.support;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CsrfTokenManagerTest {

    @Test
    void creeUnJetonEtLeConserveEnSession() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(true)).thenReturn(session);
        when(session.getAttribute(CsrfTokenManager.SESSION_ATTRIBUTE)).thenReturn(null);

        String token = CsrfTokenManager.token(request);

        assertFalse(token.isBlank());
        verify(session).setAttribute(CsrfTokenManager.SESSION_ATTRIBUTE, token);
    }

    @Test
    void reutiliseLeJetonExistant() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(true)).thenReturn(session);
        when(session.getAttribute(CsrfTokenManager.SESSION_ATTRIBUTE)).thenReturn("jeton-existant");

        assertEquals("jeton-existant", CsrfTokenManager.token(request));
    }

    @Test
    void deuxJetonsCreesSontDifferents() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(true)).thenReturn(session);
        when(session.getAttribute(CsrfTokenManager.SESSION_ATTRIBUTE)).thenReturn(null);

        assertNotEquals(CsrfTokenManager.token(request), CsrfTokenManager.token(request));
    }

    @Test
    void valideLeBonJetonEtRefuseLesAutres() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(CsrfTokenManager.SESSION_ATTRIBUTE)).thenReturn("bon-jeton");

        when(request.getParameter(CsrfTokenManager.FORM_PARAMETER)).thenReturn("bon-jeton");
        assertTrue(CsrfTokenManager.isValid(request));

        when(request.getParameter(CsrfTokenManager.FORM_PARAMETER)).thenReturn("mauvais-jeton");
        assertFalse(CsrfTokenManager.isValid(request));

        when(request.getParameter(CsrfTokenManager.FORM_PARAMETER)).thenReturn(null);
        assertFalse(CsrfTokenManager.isValid(request));
    }

    @Test
    void refuseSansSession() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(null);

        assertFalse(CsrfTokenManager.isValid(request));
    }
}
