package ma.unicampus.core.security;

import jakarta.interceptor.InvocationContext;
import ma.unicampus.core.api.dto.ExamenDtos.NoteRequest;
import ma.unicampus.core.domain.SessionExamen;
import ma.unicampus.core.service.DossierAcademiqueService;
import ma.unicampus.core.service.NoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RM08Test {
    final Audit audit = new Audit();
    final InvocationContext appel = mock(InvocationContext.class);

    @BeforeEach
    void init() throws Exception {
        audit.journal = mock(Journal.class);
        audit.acces = new Acces();
        audit.utilisateur = audit.acces.utilisateur = new Identite();
        audit.utilisateur.definir("e@test", Set.of("ETUDIANT"), 3L, null, null);
        when(appel.getMethod()).thenReturn(DossierAcademiqueService.class.getMethod("trouverParEtudiantId", Long.class));
    }

    @Test
    void lectureDuPropreDossier() throws Exception {
        when(appel.getParameters()).thenReturn(new Object[]{3L});
        audit.tracer(appel);
        verify(appel).proceed();
        verify(audit.journal).ajouter("DossierAcademiqueService.trouverParEtudiantId", "ids=3", "OK");
    }

    @Test
    void accesDirectAutreEtudiantRefuseEtTrace() throws Exception {
        when(appel.getParameters()).thenReturn(new Object[]{4L});
        assertThrows(Refus.class, () -> audit.tracer(appel));
        verify(appel, never()).proceed();
        verify(audit.journal).ajouter("DossierAcademiqueService.trouverParEtudiantId", "ids=4", "REFUS");
    }

    @Test
    void saisieParDelegueUtiliseIdentiteEtNeJournalisePasLaValeur() throws Exception {
        audit.acces = mock(Acces.class);
        audit.utilisateur.definir("prof@test", Set.of("ENSEIGNANT"), null, 501L, null);
        when(appel.getMethod()).thenReturn(NoteService.class.getMethod("saisir", NoteRequest.class));
        Object[] args = {new NoteRequest(3L, 1L, SessionExamen.NORMALE, 14.25, null)};
        when(appel.getParameters()).thenReturn(args);
        audit.tracer(appel);
        verify(audit.acces).saisie(3L, 1L);
        assertEquals(501L, ((NoteRequest) args[0]).enseignantId());
        verify(audit.journal).ajouter("NoteService.saisir", "etudiant=3,module=1,session=NORMALE", "OK");
        args[0] = new NoteRequest(3L, 1L, SessionExamen.NORMALE, 12, 502L);
        assertThrows(Refus.class, () -> audit.tracer(appel));
        verify(appel, times(1)).proceed();
    }

    @Test
    void dureeInclusiveEtBornes() {
        LocalDate jour = LocalDate.now().plusDays(1);
        assertEquals(jour, new Administration.Delegation(1L, 502L, jour, 1).fin());
        assertEquals(jour.plusDays(29), new Administration.Delegation(1L, 502L, jour, 30).fin());
        for (int n : new int[]{0, 31}) assertThrows(ma.unicampus.core.service.MetierException.class,
                () -> new Administration.Delegation(1L, 502L, jour, n).fin());
    }

    @Test
    void ignoreRolesTechniquesKeycloak() {
        assertEquals(Set.of("ADMIN"), Authentification.roles(Map.of("roles", List.of("offline_access", "ADMIN"))));
        assertTrue(Authentification.roles(null).isEmpty());
    }
}
