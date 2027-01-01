package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.DiplomeAnterieurRequest;
import ma.unicampus.core.api.dto.DiplomeAnterieurResponse;
import ma.unicampus.core.api.dto.DossierAcademiqueRequest;
import ma.unicampus.core.api.dto.DossierAcademiqueResponse;
import ma.unicampus.core.api.dto.SanctionRequest;
import ma.unicampus.core.api.dto.SanctionResponse;
import ma.unicampus.core.domain.Adresse;
import ma.unicampus.core.domain.DiplomeAnterieur;
import ma.unicampus.core.domain.DossierAcademique;
import ma.unicampus.core.domain.Etablissement;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Sanction;
import ma.unicampus.core.domain.TypeSanction;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DossierAcademiqueServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<DossierAcademique> dossierQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<DiplomeAnterieur> diplomeQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Sanction> sanctionQuery;

    @InjectMocks
    private DossierAcademiqueService service;

    private Etudiant etudiant;
    private DossierAcademique dossier;

    @BeforeEach
    void setup() throws Exception {
        Etablissement etab = new Etablissement("ENSAM", "ENSAM Meknès",
                new Adresse("Route d'Agouray", "Meknès", "50000", "Maroc"));
        Filiere filiere = new Filiere("INFO", "Informatique", etab);
        etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "0600000000", "CNE123", filiere, false);
        setId(etudiant, 5L);

        dossier = new DossierAcademique(etudiant, "Ingénierie Logicielle", "2026", 60);
        setId(dossier, 100L);
    }

    @Test
    void creerOuMettreAJourCreeUnNouveauDossier() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        mockRechercheDossier(List.of());

        DossierAcademiqueRequest req = new DossierAcademiqueRequest();
        req.setParcours("Cybersécurité");
        req.setPromotion("2026");
        req.setCreditsEctsValides(30);

        DossierAcademiqueResponse res = service.creerOuMettreAJour(5L, req);

        assertEquals(5L, res.getEtudiantId());
        assertEquals("Cybersécurité", res.getParcours());
        assertEquals(30, res.getCreditsEctsValides());
        verify(entityManager).persist(any(DossierAcademique.class));
        verify(entityManager).flush();
    }

    @Test
    void creerOuMettreAJourMetAJourUnDossierExistant() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        mockRechercheDossier(List.of(dossier));

        DossierAcademiqueRequest req = new DossierAcademiqueRequest();
        req.setParcours("IA & Data");
        req.setPromotion("2027");
        req.setCreditsEctsValides(90);

        DossierAcademiqueResponse res = service.creerOuMettreAJour(5L, req);

        assertEquals("IA & Data", res.getParcours());
        assertEquals("2027", res.getPromotion());
        assertEquals(90, res.getCreditsEctsValides());
        verify(entityManager).flush();
    }

    @Test
    void creerOuMettreAJourRefuseUnEtudiantArchive() {
        etudiant.setArchive(true);
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);

        DossierAcademiqueRequest req = new DossierAcademiqueRequest();
        req.setParcours("IA");
        req.setPromotion("2026");

        MetierException ex = assertThrows(MetierException.class,
                () -> service.creerOuMettreAJour(5L, req));
        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
    }

    @Test
    void trouverParEtudiantIdLeveNotFoundSiAbsent() {
        mockRechercheDossier(List.of());
        MetierException ex = assertThrows(MetierException.class,
                () -> service.trouverParEtudiantId(5L));
        assertEquals(MetierException.ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void ajouterEtListerDiplomes() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        mockRechercheDossier(List.of(dossier));

        DiplomeAnterieurRequest req = new DiplomeAnterieurRequest();
        req.setIntitule("Baccalauréat Sciences Maths");
        req.setEtablissementOrigine("Lycée Omar Al Khayyam");
        req.setAnneeObtention(2020);
        req.setMention("Très Bien");

        DiplomeAnterieurResponse created = service.ajouterDiplome(5L, req);
        assertEquals("Baccalauréat Sciences Maths", created.getIntitule());
        assertEquals(2020, created.getAnneeObtention());
        verify(entityManager).persist(any(DiplomeAnterieur.class));

        when(entityManager.createNamedQuery(DiplomeAnterieur.FIND_BY_DOSSIER_ID, DiplomeAnterieur.class))
                .thenReturn(diplomeQuery);
        when(diplomeQuery.setParameter("dossierId", 100L)).thenReturn(diplomeQuery);
        when(diplomeQuery.getResultList()).thenReturn(dossier.getDiplomes());

        assertEquals(1, service.listerDiplomes(5L).size());
    }

    @Test
    void supprimerDiplomeRefuseUnDiplomeDUnAutreDossier() throws Exception {
        DossierAcademique autreDossier = new DossierAcademique(etudiant, "Autre", "2025", 0);
        setId(autreDossier, 999L);
        DiplomeAnterieur diplome = new DiplomeAnterieur(autreDossier, "DUT", "EST", 2022, "Bien");
        setId(diplome, 7L);

        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        mockRechercheDossier(List.of(dossier));
        when(entityManager.find(DiplomeAnterieur.class, 7L)).thenReturn(diplome);

        MetierException ex = assertThrows(MetierException.class,
                () -> service.supprimerDiplome(5L, 7L));
        assertEquals(MetierException.ErrorCode.NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void ajouterSanctionValideDatesEtDesactive() throws Exception {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        mockRechercheDossier(List.of(dossier));

        SanctionRequest invalide = new SanctionRequest();
        invalide.setType(TypeSanction.EXCLUSION_TEMPORAIRE);
        invalide.setMotif("Fraude");
        invalide.setDateSanction(LocalDate.of(2026, 6, 10));
        invalide.setDateFin(LocalDate.of(2026, 6, 1));
        MetierException ex = assertThrows(MetierException.class,
                () -> service.ajouterSanction(5L, invalide));
        assertEquals(MetierException.ErrorCode.BAD_REQUEST, ex.getErrorCode());

        SanctionRequest valide = new SanctionRequest();
        valide.setType(TypeSanction.AVERTISSEMENT);
        valide.setMotif("Absence non justifiée");
        valide.setDateSanction(LocalDate.of(2026, 6, 1));
        valide.setDateFin(LocalDate.of(2026, 6, 30));
        SanctionResponse added = service.ajouterSanction(5L, valide);
        assertTrue(added.isActive());

        Sanction sanction = dossier.getSanctions().get(0);
        setId(sanction, 12L);
        when(entityManager.find(Sanction.class, 12L)).thenReturn(sanction);
        SanctionResponse desactivee = service.desactiverSanction(5L, 12L);
        assertFalse(desactivee.isActive());

        when(entityManager.createNamedQuery(Sanction.FIND_BY_DOSSIER_ID, Sanction.class))
                .thenReturn(sanctionQuery);
        when(sanctionQuery.setParameter("dossierId", 100L)).thenReturn(sanctionQuery);
        when(sanctionQuery.getResultList()).thenReturn(dossier.getSanctions());
        assertEquals(1, service.listerSanctions(5L).size());
    }

    private void mockRechercheDossier(List<DossierAcademique> resultats) {
        when(entityManager.createNamedQuery(eq(DossierAcademique.FIND_BY_ETUDIANT_ID), eq(DossierAcademique.class)))
                .thenReturn(dossierQuery);
        when(dossierQuery.setParameter("etudiantId", 5L)).thenReturn(dossierQuery);
        when(dossierQuery.getResultList()).thenReturn(resultats);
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
        throw new IllegalStateException("Champ id introuvable sur " + entity.getClass());
    }
}
