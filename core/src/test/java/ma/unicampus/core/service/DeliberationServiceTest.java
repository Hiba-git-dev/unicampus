package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.ExamenDtos.DeliberationResponse;
import ma.unicampus.core.domain.DecisionDeliberation;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Note;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliberationServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EvenementMetierPublisher eventPublisher;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Note> noteQuery;

    @InjectMocks
    private DeliberationService service;

    private Etudiant etudiant;
    private Semestre semestre;
    private Module m1;
    private Module m2;

    @BeforeEach
    void setup() throws Exception {
        Filiere filiere = new Filiere("INFO", "Informatique");
        semestre = new Semestre("S1-2026", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31), null, filiere);
        etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "06", "CNE123", filiere, false);
        m1 = new Module("M1", "Algo", 6, 2.0, false, 40, semestre, null);
        setId(m1, 1L);
        m2 = new Module("M2", "BD", 6, 1.0, false, 40, semestre, null);
        setId(m2, 2L);
    }

    @Test
    void calculeMoyenneEtAdmetParCompensation() {
        Note n1 = new Note(etudiant, m1, SessionExamen.NORMALE, 14.0, null);
        Note n2 = new Note(etudiant, m2, SessionExamen.NORMALE, 8.0, null);
        mockNotes(List.of(n1, n2));

        DeliberationResponse res = service.deliberer(5L, 3L);

        assertEquals(12.0, res.moyenneGenerale());
        assertEquals(DecisionDeliberation.ADMIS_COMPENSATION, res.decision());
        assertTrue(n1.isValidee());
        assertTrue(n2.isValidee());
        verify(eventPublisher).publier(eq("NOTES_PUBLIEES"), contains("ADMIS_COMPENSATION"));
    }

    @Test
    void envoieEnRattrapageSiNoteEliminatoire() {
        Note n1 = new Note(etudiant, m1, SessionExamen.NORMALE, 16.0, null);
        Note n2 = new Note(etudiant, m2, SessionExamen.NORMALE, 5.0, null);
        mockNotes(List.of(n1, n2));

        DeliberationResponse res = service.deliberer(5L, 3L);
        assertEquals(DecisionDeliberation.RATTRAPAGE, res.decision());
    }

    @Test
    void admetDirectementQuandTousModulesSuperieursA10() {
        Note n1 = new Note(etudiant, m1, SessionExamen.NORMALE, 15.0, null);
        Note n2 = new Note(etudiant, m2, SessionExamen.NORMALE, 12.0, null);
        mockNotes(List.of(n1, n2));

        DeliberationResponse res = service.deliberer(5L, 3L);
        assertEquals(DecisionDeliberation.ADMIS, res.decision());
        assertEquals(14.0, res.moyenneGenerale());
    }

    private void mockNotes(List<Note> notes) {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Semestre.class, 3L)).thenReturn(semestre);
        when(entityManager.createNamedQuery(Note.FIND_BY_ETUDIANT_AND_SEMESTRE, Note.class))
                .thenReturn(noteQuery);
        when(noteQuery.setParameter("etudiantId", 5L)).thenReturn(noteQuery);
        when(noteQuery.setParameter("semestreId", 3L)).thenReturn(noteQuery);
        when(noteQuery.getResultList()).thenReturn(notes);
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field f = entity.getClass().getDeclaredField("id");
        f.setAccessible(true);
        f.set(entity, id);
    }
}
