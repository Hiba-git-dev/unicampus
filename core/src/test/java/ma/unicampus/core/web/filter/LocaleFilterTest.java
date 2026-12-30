package ma.unicampus.core.web.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LocaleFilterTest {

    @Test
    void choixEnSessionPrioritaire() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpSession session = mock(HttpSession.class);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute(LocaleFilter.SESSION_ATTRIBUTE)).thenReturn(Locale.ENGLISH);
        when(request.getLocale()).thenReturn(Locale.FRENCH);

        assertEquals(Locale.ENGLISH, LocaleFilter.resolveLocale(request));
    }

    @Test
    void langueNavigateurSupportee() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(null);
        when(request.getLocale()).thenReturn(Locale.US);

        assertEquals(Locale.ENGLISH, LocaleFilter.resolveLocale(request));
    }

    @Test
    void francaisParDefautSiLangueNonSupportee() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession(false)).thenReturn(null);
        when(request.getLocale()).thenReturn(Locale.GERMAN);

        assertEquals(Locale.FRENCH, LocaleFilter.resolveLocale(request));
    }
}
