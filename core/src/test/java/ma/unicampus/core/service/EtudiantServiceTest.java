package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Personne;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EtudiantServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Long> countQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EvenementMetierPublisher eventPublisher;

    @InjectMocks
    private EtudiantService service;

    private Filiere filiere;
    private EtudiantRequest request;

    @BeforeEach
    void preparerDonnees() {
        filiere = new Filiere("INFO", "Informatique");

        request = new EtudiantRequest();
        request.setNom("Ali");
        request.setPrenom("Sara");
        request.setDateNaissance(LocalDate.of(2002, 5, 10));
        request.setCin("AB123");
        request.setEmail("sara@example.com");
        request.setTelephone("0600000000");
        request.setCne("CNE123");
        request.setFiliereId(10L);
        request.setBoursier(true);
    }

    @Test
    void creerRetourneUnDtoEtEnregistreLEtudiant() {
        preparerComptages(0, 0, 0);
        when(entityManager.find(Filiere.class, 10L)).thenReturn(filiere);

        EtudiantResponse response = service.creer(request);

        assertEquals("INFO", response.getFiliereCode());
        assertEquals("Informatique", response.getFiliereNom());
        assertTrue(response.isBoursier());
        assertFalse(response.isArchive());
        verify(entityManager).persist(any(Etudiant.class));
        verify(entityManager).flush();
        verify(eventPublisher).publier(eq("ETUDIANT_INSCRIT"), org.mockito.ArgumentMatchers.contains("\"cne\":\"CNE123\""));
    }

    @Test
    void creerRefuseUnCinDejaUtilise() {
        preparerComptages(1);

        EtudiantService.EtudiantServiceException exception = assertThrows(
                EtudiantService.EtudiantServiceException.class,
                () -> service.creer(request)
        );

        assertEquals("Le CIN est déjà utilisé par une autre personne.", exception.getMessage());
        verify(entityManager, never()).persist(any(Etudiant.class));
    }

    @Test
    void creerRefuseUnCneDejaUtilise() {
        preparerComptages(0, 1);

        EtudiantService.EtudiantServiceException exception = assertThrows(
                EtudiantService.EtudiantServiceException.class,
                () -> service.creer(request)
        );

        assertEquals("Le CNE est déjà utilisé par un autre étudiant.", exception.getMessage());
        verify(entityManager, never()).persist(any(Etudiant.class));
    }

    @Test
    void creerRefuseUnEmailDejaUtilise() {
        preparerComptages(0, 0, 1);

        EtudiantService.EtudiantServiceException exception = assertThrows(
                EtudiantService.EtudiantServiceException.class,
                () -> service.creer(request)
        );

        assertEquals("L’adresse email est déjà utilisée par une autre personne.", exception.getMessage());
        verify(entityManager, never()).persist(any(Etudiant.class));
    }

    @Test
    void creerRefuseUneFiliereInexistante() {
        preparerComptages(0, 0, 0);
        when(entityManager.find(Filiere.class, 10L)).thenReturn(null);

        EtudiantService.EtudiantServiceException exception = assertThrows(
                EtudiantService.EtudiantServiceException.class,
                () -> service.creer(request)
        );

        assertEquals("La filière demandée n’existe pas.", exception.getMessage());
        verify(entityManager, never()).persist(any(Etudiant.class));
    }

    @Test
    void trouverParIdRetourneLeDto() {
        Etudiant etudiant = creerEtudiant();
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);

        EtudiantResponse response = service.trouverParId(5L);

        assertEquals("CNE123", response.getCne());
        assertEquals("INFO", response.getFiliereCode());
        assertEquals("sara@example.com", response.getEmail());
    }

    @Test
    void trouverParIdRefuseUnEtudiantInexistant() {
        when(entityManager.find(Etudiant.class, 99L)).thenReturn(null);

        EtudiantService.EtudiantServiceException exception = assertThrows(
                EtudiantService.EtudiantServiceException.class,
                () -> service.trouverParId(99L)
        );

        assertEquals(EtudiantService.ErrorType.NOT_FOUND, exception.getErrorType());
        assertEquals("L’étudiant demandé n’existe pas.", exception.getMessage());
    }

    @Test
    void modifierExclutLesIdentifiantsDeLEtudiantModifieDesVerifications() {
        preparerComptages(0, 0, 0);
        Etudiant etudiant = creerEtudiant();
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Filiere.class, 10L)).thenReturn(filiere);

        EtudiantResponse response = service.modifier(5L, request);

        ArgumentCaptor<String> requetes = ArgumentCaptor.forClass(String.class);
        verify(entityManager, times(3))
                .createNamedQuery(requetes.capture(), eq(Long.class));
        assertEquals(Personne.COUNT_BY_CIN_EXCLUDING_ID, requetes.getAllValues().get(0));
        assertEquals(Etudiant.COUNT_BY_CNE_EXCLUDING_ID, requetes.getAllValues().get(1));
        assertEquals(Personne.COUNT_BY_EMAIL_EXCLUDING_ID, requetes.getAllValues().get(2));
        assertEquals("CNE123", response.getCne());
        verify(entityManager).flush();
    }

    @Test
    void modifierRefuseUnEtudiantArchive() {
        Etudiant etudiant = creerEtudiant();
        etudiant.setArchive(true);
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);

        EtudiantService.EtudiantServiceException exception = assertThrows(
                EtudiantService.EtudiantServiceException.class,
                () -> service.modifier(5L, request)
        );

        assertEquals("Un étudiant archivé ne peut pas être modifié.", exception.getMessage());
        verify(entityManager, never()).createNamedQuery(anyString(), eq(Long.class));
        verify(entityManager, never()).flush();
    }

    @Test
    void archiverMarqueLEtudiantSansLeSupprimer() {
        Etudiant etudiant = creerEtudiant();
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);

        EtudiantResponse response = service.archiver(5L);

        assertTrue(response.isArchive());
        verify(entityManager).flush();
        verify(entityManager, never()).remove(any());
    }

    private void preparerComptages(long... resultats) {
        when(entityManager.createNamedQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
        int[] index = {0};
        when(countQuery.getSingleResult()).thenAnswer(invocation -> resultats[index[0]++]);
    }

    private Etudiant creerEtudiant() {
        return new Etudiant(
                "Ali",
                "Sara",
                LocalDate.of(2002, 5, 10),
                "AB123",
                "sara@example.com",
                "0600000000",
                "CNE123",
                filiere,
                false
        );
    }
}
