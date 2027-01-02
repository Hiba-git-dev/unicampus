package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Semestre;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RappelSchedulerTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private InscriptionService inscriptionService;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EvenementMetierPublisher eventPublisher;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Semestre> semestreQuery;

    @InjectMocks
    private RappelScheduler scheduler;

    @Test
    void executeExpirationsEtRappels() {
        when(inscriptionService.traiterExpirations(any(Instant.class)))
                .thenReturn(new InscriptionService.ResultatExpirations(1, 0, 1));
        scheduler.executerExpirationsRM01();
        verify(inscriptionService).traiterExpirations(any(Instant.class));

        Filiere filiere = new Filiere("INFO", "Informatique");
        filiere.setResponsable(new ma.unicampus.core.domain.Enseignant(
                "Resp", "Filiere", LocalDate.of(1980, 1, 1),
                "CIN-R", "resp.info@example.com", "06", "Info", "PES"));
        Semestre s = new Semestre("S1-2026", 1, "2026-2027",
                LocalDate.now(), LocalDate.now().plusMonths(4),
                LocalDate.now().plusDays(2), filiere);

        when(entityManager.createNamedQuery(Semestre.FIND_INSCRIPTIONS_ECHUES_ENTRE, Semestre.class))
                .thenReturn(semestreQuery);
        when(semestreQuery.setParameter(anyString(), any())).thenReturn(semestreQuery);
        when(semestreQuery.getResultList()).thenReturn(List.of(s));

        scheduler.executerRappelsInscription();
        verify(eventPublisher).publier(eq("RAPPEL_INSCRIPTION"), contains("S1-2026"));
        verify(eventPublisher).publier(eq("RAPPEL_INSCRIPTION"), contains("\"destinataire\":\"resp.info@example.com\""));
    }
}
