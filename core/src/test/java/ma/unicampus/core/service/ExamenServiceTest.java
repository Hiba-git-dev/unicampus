package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.ExamenDtos.ExamenRequest;
import ma.unicampus.core.api.dto.ExamenDtos.ExamenResponse;
import ma.unicampus.core.domain.Adresse;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etablissement;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Salle;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.domain.SessionExamen;
import ma.unicampus.core.domain.TypeSalle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamenServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EvenementMetierPublisher eventPublisher;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Long> countQuery;

    @InjectMocks
    private ExamenService service;

    private Module module;
    private Salle salle;
    private Enseignant surveillant;
    private ExamenRequest request;

    @BeforeEach
    void setup() {
        Etablissement etab = new Etablissement("ENSAM", "ENSAM", new Adresse("R", "M", "50000", "MA"));
        Filiere filiere = new Filiere("INFO", "Informatique", etab);
        Semestre semestre = new Semestre("S1", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31), null, filiere);
        surveillant = new Enseignant("Hajji", "Tarik", LocalDate.of(1980, 1, 1),
                "EE1", "prof@example.com", "06", "J2EE", "PES");
        module = new Module("J2EE", "Java EE", 6, 2.0, false, 40, semestre, surveillant);
        salle = new Salle("A1", "Amphi 1", 100, TypeSalle.AMPHI, etab);
        request = new ExamenRequest(1L, SessionExamen.NORMALE, 2L, 3L,
                LocalDateTime.of(2027, 1, 20, 9, 0),
                LocalDateTime.of(2027, 1, 20, 11, 0));
    }

    @Test
    void planifierExamenPublieEvenementJms() {
        when(entityManager.find(Module.class, 1L)).thenReturn(module);
        when(entityManager.find(Salle.class, 2L)).thenReturn(salle);
        when(entityManager.find(Enseignant.class, 3L)).thenReturn(surveillant);
        when(entityManager.createNamedQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(0L, 0L);

        ExamenResponse res = service.planifier(request);
        assertEquals("J2EE", res.moduleCode());
        assertEquals(SessionExamen.NORMALE, res.session());
        verify(eventPublisher).publier(eq("EXAMEN_PLANIFIE"), contains("NORMALE"));
        verify(eventPublisher).publier(eq("EXAMEN_PLANIFIE"), contains("\"destinataire\":\"prof@example.com\""));
    }

    @Test
    void refuseConflitSalleOuDatesInvalides() {
        ExamenRequest invalide = new ExamenRequest(1L, SessionExamen.NORMALE, 2L, 3L,
                LocalDateTime.of(2027, 1, 20, 11, 0),
                LocalDateTime.of(2027, 1, 20, 9, 0));
        assertThrows(MetierException.class, () -> service.planifier(invalide));

        when(entityManager.find(Module.class, 1L)).thenReturn(module);
        when(entityManager.find(Salle.class, 2L)).thenReturn(salle);
        when(entityManager.find(Enseignant.class, 3L)).thenReturn(surveillant);
        when(entityManager.createNamedQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
        when(countQuery.getSingleResult()).thenReturn(1L);
        assertThrows(MetierException.class, () -> service.planifier(request));
    }
}
