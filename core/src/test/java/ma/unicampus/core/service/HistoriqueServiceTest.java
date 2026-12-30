package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.EvenementHistoriqueRequest;
import ma.unicampus.core.api.dto.EvenementHistoriqueResponse;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.EvenementHistorique;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.TypeEvenementHistorique;
import org.junit.jupiter.api.BeforeEach;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HistoriqueServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<EvenementHistorique> query;

    @InjectMocks
    private HistoriqueService service;

    private Etudiant etudiant;

    @BeforeEach
    void setup() {
        Filiere filiere = new Filiere("INFO", "Informatique");
        etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "0600000000", "CNE123", filiere, false);
    }

    @Test
    void enregistrerPersisteEvenementAvecDateParDefaut() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);

        EvenementHistoriqueRequest req = new EvenementHistoriqueRequest();
        req.setType(TypeEvenementHistorique.INSCRIPTION);
        req.setTitre("Inscription Semestre 1");
        req.setDescription("Validation administrative");
        req.setReferenceSource("INSC-2026-01");

        EvenementHistoriqueResponse res = service.enregistrer(5L, req);

        assertEquals(TypeEvenementHistorique.INSCRIPTION, res.getType());
        assertEquals("Inscription Semestre 1", res.getTitre());
        assertNotNull(res.getDateEvenement());
        verify(entityManager).persist(any(EvenementHistorique.class));
        verify(entityManager).flush();
    }

    @Test
    void listerSansFiltreUtiliseLaRequeteComplete() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.createNamedQuery(EvenementHistorique.FIND_BY_ETUDIANT_ID, EvenementHistorique.class))
                .thenReturn(query);
        when(query.setParameter("etudiantId", 5L)).thenReturn(query);
        EvenementHistorique ev = new EvenementHistorique(
                etudiant, TypeEvenementHistorique.NOTE, "Note Java EE", "16/20",
                Instant.parse("2026-05-01T10:00:00Z"), "NOTE-42"
        );
        when(query.getResultList()).thenReturn(List.of(ev));

        List<EvenementHistoriqueResponse> res = service.lister(5L, null);
        assertEquals(1, res.size());
        assertEquals(TypeEvenementHistorique.NOTE, res.get(0).getType());
    }

    @Test
    void listerAvecTypeFiltreCorrectement() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.createNamedQuery(
                EvenementHistorique.FIND_BY_ETUDIANT_ID_AND_TYPE, EvenementHistorique.class))
                .thenReturn(query);
        when(query.setParameter("etudiantId", 5L)).thenReturn(query);
        when(query.setParameter("type", TypeEvenementHistorique.STAGE)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of());

        assertEquals(0, service.lister(5L, TypeEvenementHistorique.STAGE).size());
    }

    @Test
    void listerRefuseUnEtudiantInexistant() {
        when(entityManager.find(Etudiant.class, 99L)).thenReturn(null);
        MetierException ex = assertThrows(MetierException.class,
                () -> service.lister(99L, null));
        assertEquals(MetierException.ErrorCode.NOT_FOUND, ex.getErrorCode());
    }
}
