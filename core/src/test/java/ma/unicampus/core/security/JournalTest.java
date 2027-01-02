package ma.unicampus.core.security;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JournalTest {
    @Test
    void tousLesAppelantsDuPortailPeuventTracerSeulAdminLit() throws Exception {
        var ajouter = Journal.class.getMethod("ajouter", String.class, String.class, String.class);
        assertEquals(Identite.ROLES, Set.of(ajouter.getAnnotation(RolesAllowed.class).value()));
        assertEquals(TransactionAttributeType.REQUIRES_NEW, ajouter.getAnnotation(TransactionAttribute.class).value());
        var lire = Journal.class.getMethod("lire", long.class, int.class, Journal.Filtre.class);
        assertArrayEquals(new String[]{"ADMIN"}, lire.getAnnotation(RolesAllowed.class).value());
    }

    @Test
    void journaliseLePrincipalEtFiltresParametres() {
        var journal = new Journal();
        journal.em = mock(EntityManager.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        journal.requete = mock(HttpServletRequest.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(journal.requete.getUserPrincipal()).thenReturn(() -> "unicampus-services");
        when(journal.requete.isUserInRole("SERVICE")).thenReturn(true);
        when(journal.requete.getHeader("X-Real-IP")).thenReturn("192.0.2.5");
        when(journal.requete.getRemoteAddr()).thenReturn("127.0.0.1");
        var query = mock(Query.class, withSettings().mockMaker(MockMakers.SUBCLASS).defaultAnswer(RETURNS_SELF));
        when(journal.em.createNativeQuery(anyString())).thenReturn(query);
        journal.ajouter("EtudiantService.trouverParId", "ids=1", "OK");
        verify(query).setParameter(1, "unicampus-services");
        verify(query).setParameter(5, "127.0.0.1");
        when(query.getResultList()).thenReturn(List.<Object[]>of(
                new Object[]{4L, "2026-01-01", "admin", "GET", "1", "REFUS", "::1"}));
        var lignes = journal.lire(12, 1001, new Journal.Filtre(" admin ", null, "REFUS"));
        assertEquals("admin", lignes.getFirst().acteur());
        verify(query).setParameter(2, "admin");
        verify(query).setParameter(3, "");
        verify(query).setParameter(4, "REFUS");
        verify(query).setMaxResults(1000);
    }
}
