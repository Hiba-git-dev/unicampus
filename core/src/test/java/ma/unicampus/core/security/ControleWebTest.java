package ma.unicampus.core.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import java.util.Set;

import static org.mockito.Mockito.*;

class ControleWebTest {
    final ControleWeb filtre = new ControleWeb();
    final HttpServletRequest req = mock(HttpServletRequest.class, withSettings().mockMaker(MockMakers.SUBCLASS));
    final HttpServletResponse res = mock(HttpServletResponse.class, withSettings().mockMaker(MockMakers.SUBCLASS));
    final FilterChain chaine = mock(FilterChain.class, withSettings().mockMaker(MockMakers.SUBCLASS));

    ControleWebTest() {
        filtre.identite = new Identite();
        filtre.journal = mock(Journal.class);
        when(req.getContextPath()).thenReturn("/core");
        when(req.getMethod()).thenReturn("GET");
    }

    @Test
    void serviceRestreintAuContactEtRefusTrace() throws Exception {
        filtre.identite.definir("unicampus-services", Set.of("SERVICE"), null, null, null);
        when(req.getRequestURI()).thenReturn("/core/api/v1/etudiants/1");
        filtre.doFilter(req, res, chaine);
        verify(chaine).doFilter(req, res);
        verifyNoInteractions(filtre.journal);
        when(req.getRequestURI()).thenReturn("/core/api/v1/etudiants/1/dossier");
        when(res.getStatus()).thenReturn(403);
        filtre.doFilter(req, res, chaine);
        verify(res).sendError(403);
        verifyNoMoreInteractions(chaine);
        verify(filtre.journal).ajouter("GET", "/api/v1/etudiants/1/dossier", "REFUS");
    }

    @Test
    void unChangementDeCompteInvalideLaSessionPrecedente() throws Exception {
        var session = mock(HttpSession.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(req.getRequestURI()).thenReturn("/core/notes");
        when(req.getSession(false)).thenReturn(session);
        when(req.getUserPrincipal()).thenReturn(() -> "b@test");
        when(session.getAttribute("campus.principal")).thenReturn("a@test");
        filtre.doFilter(req, res, chaine);
        verify(session).invalidate();
        verify(res).sendError(403);
        verifyNoInteractions(chaine);
    }

    @Test
    void classeVirtuelleHorsPerimetre() throws Exception {
        filtre.identite.definir("admin@test", Set.of("ADMIN"), null, null, null);
        when(req.getRequestURI()).thenReturn("/core/ws/classe/1");
        filtre.doFilter(req, res, chaine);
        verify(res).sendError(403);
        verifyNoInteractions(chaine);
    }
}
