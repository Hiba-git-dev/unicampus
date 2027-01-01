package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import ma.unicampus.core.api.dto.ExamenDtos.DecisionModuleResponse;
import ma.unicampus.core.api.dto.ExamenDtos.DeliberationResponse;
import ma.unicampus.core.domain.DecisionDeliberation;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentPdfServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @InjectMocks
    private DocumentPdfService service;

    @Test
    void genereReleveEtAttestationPdfValides() {
        Filiere filiere = new Filiere("INFO", "Informatique");
        Etudiant etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "06", "CNE123", filiere, false);
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);

        byte[] attestation = service.genererAttestationScolarite(5L);
        assertTrue(attestation.length > 500);
        assertEquals("%PDF-", new String(attestation, 0, 5));

        DeliberationResponse delib = new DeliberationResponse(
                1L, 5L, 2L, "S1-2026", 14.5, DecisionDeliberation.ADMIS,
                List.of(new DecisionModuleResponse(10L, "J2EE", "Java EE", 14.5, 2.0, 6, DecisionDeliberation.ADMIS)),
                Instant.now()
        );
        byte[] releve = service.genererReleveNotes(5L, delib);
        assertTrue(releve.length > 500);
        assertEquals("%PDF-", new String(releve, 0, 5));
    }
}
