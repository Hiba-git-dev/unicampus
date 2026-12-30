package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.InscriptionPedagogique;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Semestre;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RM07Test {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Number> creditsQuery;

    @InjectMocks
    private InscriptionService service;

    private Etudiant etudiant;
    private Module moduleDernierePlace;

    @BeforeEach
    void setup() throws Exception {
        Filiere filiere = new Filiere("INFO", "Informatique");
        Semestre semestre = new Semestre("S1", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31), null, filiere);
        moduleDernierePlace = new Module("OPT-CLOUD", "Cloud", 6, 1.0, true, 30, semestre, null);
        moduleDernierePlace.setPlacesOccupees(29);
        etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "06", "CNE123", filiere, false);
        Field idField = etudiant.getClass().getSuperclass().getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(etudiant, 5L);
    }

    @Test
    void convertitOptimisticLockExceptionEnMessageClairDernierePlace() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 10L)).thenReturn(moduleDernierePlace);
        when(entityManager.createNamedQuery(InscriptionPedagogique.SUM_CREDITS_ACTIFS_SEMESTRE, Number.class))
                .thenReturn(creditsQuery);
        when(creditsQuery.setParameter("etudiantId", 5L)).thenReturn(creditsQuery);
        when(creditsQuery.setParameter("semestreId", moduleDernierePlace.getSemestre().getId()))
                .thenReturn(creditsQuery);
        when(creditsQuery.getSingleResult()).thenReturn(6);
        doThrow(new OptimisticLockException("Version mismatch")).when(entityManager).flush();

        MetierException ex = assertThrows(MetierException.class,
                () -> service.inscrire(new InscriptionRequest(5L, 10L, false, null), Instant.now()));

        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("dernière place"));
        assertTrue(ex.getMessage().contains("RM-07"));
    }

    @Test
    void refuseInscriptionLorsqueModuleDejaComplet() {
        moduleDernierePlace.setPlacesOccupees(30);
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 10L)).thenReturn(moduleDernierePlace);
        when(entityManager.createNamedQuery(InscriptionPedagogique.SUM_CREDITS_ACTIFS_SEMESTRE, Number.class))
                .thenReturn(creditsQuery);
        when(creditsQuery.setParameter("etudiantId", 5L)).thenReturn(creditsQuery);
        when(creditsQuery.setParameter("semestreId", moduleDernierePlace.getSemestre().getId()))
                .thenReturn(creditsQuery);
        when(creditsQuery.getSingleResult()).thenReturn(6);

        MetierException ex = assertThrows(MetierException.class,
                () -> service.inscrire(new InscriptionRequest(5L, 10L, false, null), Instant.now()));

        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("complet"));
    }
}
