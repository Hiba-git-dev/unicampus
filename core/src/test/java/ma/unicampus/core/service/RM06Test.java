package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.ExamenDtos.NoteRequest;
import ma.unicampus.core.api.dto.ExamenDtos.NoteResponse;
import ma.unicampus.core.domain.Absence;
import ma.unicampus.core.domain.DelegationNote;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Note;
import ma.unicampus.core.domain.Seance;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.domain.SessionExamen;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RM06Test {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Long> countQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Note> noteQuery;

    @InjectMocks
    private NoteService noteService;

    private Etudiant etudiant;
    private Module module;
    private Enseignant responsable;
    private Enseignant delegue;

    @BeforeEach
    void setup() throws Exception {
        Filiere filiere = new Filiere("INFO", "Informatique");
        Semestre semestre = new Semestre("S1", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31), null, filiere);
        responsable = new Enseignant("Hajji", "Tarik", LocalDate.of(1980, 1, 1),
                "EE1", "prof@example.com", "06", "J2EE", "PES");
        setId(responsable, 10L);
        delegue = new Enseignant("Bennani", "Karim", LocalDate.of(1985, 1, 1),
                "EE2", "delegue@example.com", "06", "J2EE", "PA");
        setId(delegue, 11L);
        module = new Module("J2EE", "Java EE", 6, 2.0, false, 40, semestre, responsable);
        setId(module, 20L);
        etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "06", "CNE123", filiere, false);
        setId(etudiant, 5L);
    }

    @Test
    void exclutEtudiantDeLaSessionNormaleAuDelaDe25PourCentAbsences() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 20L)).thenReturn(module);
        when(entityManager.find(Enseignant.class, 10L)).thenReturn(responsable);

        when(entityManager.createNamedQuery(Seance.COUNT_BY_MODULE, Long.class)).thenReturn(countQuery);
        when(countQuery.setParameter("moduleId", 20L)).thenReturn(countQuery);
        when(entityManager.createNamedQuery(Absence.COUNT_BY_ETUDIANT_AND_MODULE, Long.class)).thenReturn(countQuery);
        when(countQuery.setParameter("etudiantId", 5L)).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(10L, 3L); // 30% > 25%

        MetierException ex = assertThrows(MetierException.class,
                () -> noteService.saisir(new NoteRequest(5L, 20L, SessionExamen.NORMALE, 14.0, 10L)));
        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("25 %"));
        assertTrue(ex.getMessage().contains("RM-06"));
    }

    @Test
    void autoriseRattrapageEtDelegationActiveEtRefuseNoteHorsBornes() {
        MetierException horsBornes = assertThrows(MetierException.class,
                () -> noteService.saisir(new NoteRequest(5L, 20L, SessionExamen.NORMALE, 21.0, 10L)));
        assertEquals(MetierException.ErrorCode.BAD_REQUEST, horsBornes.getErrorCode());

        LocalDate jour = LocalDate.of(2026, 12, 15);
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 20L)).thenReturn(module);
        when(entityManager.find(Enseignant.class, 11L)).thenReturn(delegue);
        when(entityManager.createNamedQuery(DelegationNote.COUNT_ACTIVE, Long.class)).thenReturn(countQuery);
        when(countQuery.setParameter("moduleId", 20L)).thenReturn(countQuery);
        when(countQuery.setParameter("delegueId", 11L)).thenReturn(countQuery);
        when(countQuery.setParameter("dateJour", jour)).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(1L);

        when(entityManager.createNamedQuery(Note.FIND_BY_ETUDIANT_AND_MODULE, Note.class)).thenReturn(noteQuery);
        when(noteQuery.setParameter("etudiantId", 5L)).thenReturn(noteQuery);
        when(noteQuery.setParameter("moduleId", 20L)).thenReturn(noteQuery);
        when(noteQuery.getResultList()).thenReturn(List.of());

        NoteResponse saved = noteService.saisir(
                new NoteRequest(5L, 20L, SessionExamen.RATTRAPAGE, 12.5, 11L), jour);
        assertEquals(12.5, saved.valeur());
        assertEquals(SessionExamen.RATTRAPAGE, saved.session());
        verify(entityManager).persist(any(Note.class));
    }

    @Test
    void refuseSaisieSansDelegationActive() {
        LocalDate jour = LocalDate.of(2026, 12, 15);
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 20L)).thenReturn(module);
        when(entityManager.find(Enseignant.class, 11L)).thenReturn(delegue);
        when(entityManager.createNamedQuery(DelegationNote.COUNT_ACTIVE, Long.class)).thenReturn(countQuery);
        when(countQuery.setParameter("moduleId", 20L)).thenReturn(countQuery);
        when(countQuery.setParameter("delegueId", 11L)).thenReturn(countQuery);
        when(countQuery.setParameter("dateJour", jour)).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(0L);

        MetierException ex = assertThrows(MetierException.class,
                () -> noteService.saisir(new NoteRequest(5L, 20L, SessionExamen.NORMALE, 12.0, 11L), jour));
        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
    }

    private static void setId(Object entity, Long id) throws Exception {
        Class<?> type = entity.getClass();
        while (type != null) {
            try {
                Field f = type.getDeclaredField("id");
                f.setAccessible(true);
                f.set(entity, id);
                return;
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            }
        }
        throw new IllegalStateException("id introuvable");
    }
}
