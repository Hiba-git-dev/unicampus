package ma.unicampus.core.security;

import jakarta.interceptor.InvocationContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.domain.DelegationNote;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.service.MetierException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DelegationTest {
    private final Administration service = new Administration();
    private final Identite titulaire = new Identite();
    private final Module module = mock(Module.class);
    private final Enseignant prof = mock(Enseignant.class);
    private final Enseignant collegue = mock(Enseignant.class);
    private final LocalDate debut = LocalDate.of(2026, 10, 12);
    private final Administration.Delegation demande = new Administration.Delegation(1L, 502L, debut, 30);

    @BeforeEach
    void preparer() {
        service.horloge = Clock.fixed(Instant.parse("2026-10-12T09:00:00Z"), ZoneOffset.UTC);
        service.em = mock(EntityManager.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        service.utilisateur = titulaire;
        titulaire.definir("a@example.test", Set.of("ENSEIGNANT"), null, 501L, null);
        when(service.em.find(Module.class, 1L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(module);
        when(service.em.find(Enseignant.class, 502L)).thenReturn(collegue);
        when(prof.getId()).thenReturn(501L);
        when(module.getResponsable()).thenReturn(prof);
    }

    @Test
    void titulaireUniquementEtPasDeRetroactivite() {
        assertThrows(Refus.class, () -> service.deleguer(new Administration.Delegation(2L, 502L, debut, 1)));
        assertThrows(MetierException.class, () -> service.deleguer(new Administration.Delegation(1L, 501L, debut, 1)));
        assertThrows(MetierException.class, () -> service.deleguer(new Administration.Delegation(1L, 502L, debut.minusDays(1), 1)));
        when(prof.getId()).thenReturn(503L);
        assertThrows(Refus.class, () -> service.deleguer(demande));
        verify(service.em, never()).persist(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void enregistrementBorneTraceEtPasDeChevauchement() throws Exception {
        var query = (TypedQuery<Long>) mock(TypedQuery.class, withSettings().mockMaker(MockMakers.SUBCLASS).defaultAnswer(RETURNS_SELF));
        when(service.em.createQuery(anyString(), eq(Long.class))).thenReturn(query);
        when(query.getSingleResult()).thenReturn(0L, 1L);
        var audit = new Audit();
        audit.journal = mock(Journal.class);
        var appel = mock(InvocationContext.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(appel.getMethod()).thenReturn(Administration.class.getMethod("deleguer", Administration.Delegation.class));
        when(appel.getParameters()).thenReturn(new Object[]{demande});
        when(appel.proceed()).thenAnswer(invocation -> service.deleguer(demande));
        audit.tracer(appel);
        var objet = ArgumentCaptor.forClass(DelegationNote.class);
        verify(service.em).persist(objet.capture());
        assertEquals(debut, objet.getValue().getDateDebut());
        assertEquals(debut.plusDays(29), objet.getValue().getDateFin());
        assertSame(module, objet.getValue().getModule());
        assertSame(collegue, objet.getValue().getDelegue());
        verify(audit.journal).ajouter("Administration.deleguer",
                "module=1,delegue=502,debut=2026-10-12,jours=30", "OK");
        assertThrows(MetierException.class, () -> service.deleguer(demande));
    }

    @Test
    @SuppressWarnings("unchecked")
    void accesBorneAuModuleEtAuJourCourant() {
        Acces acces = new Acces();
        acces.em = service.em;
        acces.utilisateur = new Identite();
        acces.utilisateur.definir("b@example.test", Set.of("ENSEIGNANT"), null, 502L, null);
        when(service.em.find(Module.class, 1L)).thenReturn(module);
        var requete = (TypedQuery<Long>) mock(TypedQuery.class, withSettings().mockMaker(MockMakers.SUBCLASS).defaultAnswer(RETURNS_SELF));
        when(service.em.createNamedQuery(DelegationNote.COUNT_ACTIVE, Long.class)).thenReturn(requete);
        when(requete.getSingleResult()).thenReturn(0L, 1L, 1L, 0L);
        for (int j : new int[]{-1, 0, 29, 30}) {
            LocalDate date = debut.plusDays(j);
            acces.horloge = Clock.fixed(date.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
            assertEquals(j >= 0 && j < 30, acces.module(1L));
            verify(requete).setParameter("dateJour", date);
            assertFalse(acces.module(2L));
        }
        verify(requete, times(4)).setParameter("delegueId", 502L);
    }
}
