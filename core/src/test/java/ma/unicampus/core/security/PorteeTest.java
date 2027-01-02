package ma.unicampus.core.security;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Note;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.service.EtudiantService;
import ma.unicampus.core.service.NoteService;
import ma.unicampus.core.web.dashboard.DashboardService;
import org.junit.jupiter.api.Test;
import org.mockito.MockMakers;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PorteeTest {
    static void injecter(Object objet, String nom, Object valeur) throws Exception {
        var champ = objet.getClass().getDeclaredField(nom);
        champ.setAccessible(true);
        champ.set(objet, valeur);
    }

    @Test
    void etudiantLieEtFiliereDistincts() {
        var acces = new Acces();
        acces.utilisateur = new Identite();
        acces.utilisateur.definir("etudiant", Set.of("ETUDIANT"), 7L, null, null);
        assertDoesNotThrow(() -> acces.etudiant(7L));
        assertThrows(Refus.class, () -> acces.etudiant(8L));
        acces.utilisateur.definir("responsable", Set.of("RESPONSABLE_FILIERE"), null, null, 2L);
        assertDoesNotThrow(() -> acces.filiere(2L));
        assertThrows(Refus.class, () -> acces.filiere(1L));
    }

    @Test
    @SuppressWarnings("unchecked")
    void exportLimiteLaFiliereEtLesDonneesAcademiques() throws Exception {
        var id = new Identite();
        var em = mock(EntityManager.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var service = new DashboardService();
        injecter(service, "identite", id);
        injecter(service, "entityManager", em);
        var filtres = new DashboardService.Filtres(null, null, null, null, null);
        for (String role : List.of("BIBLIOTHECAIRE", "COMPTABLE")) {
            id.definir("test", Set.of(role), null, null, null);
            assertTrue(service.indicateurs(filtres).tauxParModule().isEmpty());
        }
        id.definir("resp", Set.of("RESPONSABLE_FILIERE"), null, null, 2L);
        assertThrows(Refus.class, () -> service.indicateurs(
                new DashboardService.Filtres(null, 1L, null, null, null)));
        verifyNoInteractions(em);
        var lignes = (TypedQuery<Object[]>) mock(TypedQuery.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var nombre = (TypedQuery<Long>) mock(TypedQuery.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        when(em.createQuery(contains("filiere.id = :filiereId"), eq(Object[].class))).thenReturn(lignes);
        when(em.createQuery(contains("filiere.id = :filiereId"), eq(Long.class))).thenReturn(nombre);
        when(nombre.getSingleResult()).thenReturn(0L);
        service.indicateurs(filtres);
        verify(lignes, times(2)).setParameter("filiereId", 2L);
        verify(nombre, times(2)).setParameter("filiereId", 2L);
        id.definir("admin", Set.of("ADMIN"), null, null, null);
        assertTrue(service.indicateurs(filtres).tauxParModule().isEmpty());
        verify(em, times(1)).createQuery(contains("FROM Note"), eq(Object[].class));
    }

    @Test
    void dtoDuServiceLimiteAuContact() throws Exception {
        var service = new EtudiantService();
        var em = mock(EntityManager.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var e = mock(Etudiant.class);
        when(em.find(Etudiant.class, 1L)).thenReturn(e);
        when(e.getCin()).thenReturn("masque");
        when(e.getEmail()).thenReturn("contact@example.test");
        when(e.getTelephone()).thenReturn("0600");
        var id = new Identite();
        id.definir("unicampus-services", Set.of("SERVICE"), null, null, null);
        injecter(service, "entityManager", em);
        injecter(service, "identite", id);
        var dto = service.trouverParId(1L);
        assertNull(dto.getCin());
        assertNull(dto.getCne());
        assertEquals("0600", dto.getTelephone());
        assertEquals("contact@example.test", dto.getEmail());
        id.definir("prof", Set.of("ENSEIGNANT"), null, 4L, null);
        assertNull(service.trouverParId(1L).getTelephone());
    }

    @Test
    @SuppressWarnings("unchecked")
    void etudiantNeLitQueLesNotesPublieesEtProfQueSonModule() throws Exception {
        var em = mock(EntityManager.class, withSettings().mockMaker(MockMakers.SUBCLASS));
        var acces = mock(Acces.class);
        var id = new Identite();
        var service = new NoteService();
        injecter(service, "entityManager", em);
        injecter(service, "identite", id);
        injecter(service, "acces", acces);
        var query = (TypedQuery<Note>) mock(TypedQuery.class, withSettings().mockMaker(MockMakers.SUBCLASS).defaultAnswer(RETURNS_SELF));
        when(em.createNamedQuery(Note.FIND_BY_ETUDIANT_AND_SEMESTRE, Note.class)).thenReturn(query);
        var a = mock(Module.class);
        var b = mock(Module.class);
        when(a.getId()).thenReturn(1L);
        when(b.getId()).thenReturn(2L);
        var publiee = new Note(mock(Etudiant.class), a, null, 10, null);
        publiee.setValidee(true);
        var privee = new Note(mock(Etudiant.class), b, null, 11, null);
        when(query.getResultList()).thenReturn(List.of(publiee, privee));
        id.definir("etudiant", Set.of("ETUDIANT"), 7L, null, null);
        var vues = service.listerParEtudiantEtSemestre(7L, 1L);
        assertEquals(1, vues.size());
        assertEquals(1L, vues.getFirst().moduleId());
        id.definir("prof", Set.of("ENSEIGNANT"), null, 4L, null);
        when(acces.module(2L)).thenReturn(true);
        vues = service.listerParEtudiantEtSemestre(7L, 1L);
        assertEquals(1, vues.size());
        assertEquals(2L, vues.getFirst().moduleId());
    }
}
