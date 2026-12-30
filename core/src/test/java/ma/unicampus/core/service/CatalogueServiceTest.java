package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.CatalogueDtos.EtablissementRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.GroupeRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.ModuleRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.ModuleResponse;
import ma.unicampus.core.api.dto.CatalogueDtos.SalleRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SemestreRequest;
import ma.unicampus.core.domain.Adresse;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etablissement;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Groupe;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Salle;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.domain.TypeSalle;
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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogueServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private ReferentielCache referentielCache;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Semestre> semestreQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Module> moduleQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Salle> salleQuery;

    @InjectMocks
    private CatalogueService service;

    private Etablissement etab;
    private Filiere filiere;
    private Semestre semestre;
    private Enseignant enseignant;
    private Module prerequis;

    @BeforeEach
    void setup() throws Exception {
        etab = new Etablissement("ENSAM", "ENSAM Meknès", new Adresse("Route Agouray", "Meknès", "50000", "Maroc"));
        setId(etab, 1L);
        filiere = new Filiere("INFO", "Informatique", etab);
        setId(filiere, 2L);
        semestre = new Semestre("S1-2026", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31),
                LocalDate.of(2026, 10, 15), filiere);
        setId(semestre, 3L);
        enseignant = new Enseignant("Hajji", "Tarik", LocalDate.of(1980, 1, 1),
                "EE111", "prof@example.com", "0611111111", "J2EE", "PES");
        setId(enseignant, 4L);
        prerequis = new Module("JAVA-1", "Java Bases", 6, 2.0, false, 40, semestre, enseignant);
        setId(prerequis, 5L);
    }

    @Test
    void creerEtablissementSemestreGroupeEtSalle() {
        var etabRes = service.creerEtablissement(new EtablissementRequest(
                "UPF", "Université Privée de Fès", "Lotissement", "Fès", "30000", "Maroc"));
        assertEquals("UPF", etabRes.code());
        verify(entityManager).persist(any(Etablissement.class));

        when(entityManager.find(Filiere.class, 2L)).thenReturn(filiere);
        var semRes = service.creerSemestre(new SemestreRequest(
                "S2-2026", 2, "2026-2027",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30), null, 2L));
        assertEquals("S2-2026", semRes.code());

        when(entityManager.find(Semestre.class, 3L)).thenReturn(semestre);
        var grpRes = service.creerGroupe(new GroupeRequest("G1", "Groupe 1", 30, 3L));
        assertEquals("G1", grpRes.code());
        verify(entityManager).persist(any(Groupe.class));

        when(entityManager.find(Etablissement.class, 1L)).thenReturn(etab);
        var salleRes = service.creerSalle(new SalleRequest("A101", "Amphi 1", 120, TypeSalle.AMPHI, 1L));
        assertEquals("A101", salleRes.code());
        verify(entityManager).persist(any(Salle.class));
    }

    @Test
    void creerSemestreRefuseDatesInvalides() {
        MetierException ex = assertThrows(MetierException.class, () -> service.creerSemestre(
                new SemestreRequest("S1", 1, "2026-2027",
                        LocalDate.of(2026, 6, 1), LocalDate.of(2026, 5, 1), null, 2L)
        ));
        assertEquals(MetierException.ErrorCode.BAD_REQUEST, ex.getErrorCode());
    }

    @Test
    void creerModuleAvecPrerequisEtLister() {
        when(entityManager.find(Semestre.class, 3L)).thenReturn(semestre);
        when(entityManager.find(Enseignant.class, 4L)).thenReturn(enseignant);
        when(entityManager.find(Module.class, 5L)).thenReturn(prerequis);

        ModuleResponse res = service.creerModule(new ModuleRequest(
                "J2EE-1", "Programmation Distribuée J2EE", 6, 2.5, true, 30, 3L, 4L, Set.of(5L)));

        assertEquals("J2EE-1", res.code());
        assertTrue(res.prerequisIds().contains(5L));
        verify(entityManager).persist(any(Module.class));

        when(entityManager.createNamedQuery(Module.FIND_BY_SEMESTRE, Module.class)).thenReturn(moduleQuery);
        when(moduleQuery.setParameter("semestreId", 3L)).thenReturn(moduleQuery);
        when(moduleQuery.getResultList()).thenReturn(List.of(prerequis));
        assertEquals(1, service.listerModulesParSemestre(3L).size());

        when(entityManager.createNamedQuery(Semestre.FIND_BY_FILIERE, Semestre.class)).thenReturn(semestreQuery);
        when(semestreQuery.setParameter("filiereId", 2L)).thenReturn(semestreQuery);
        when(semestreQuery.getResultList()).thenReturn(List.of(semestre));
        assertEquals(1, service.listerSemestresParFiliere(2L).size());

        when(entityManager.createNamedQuery(Salle.FIND_ALL, Salle.class)).thenReturn(salleQuery);
        when(salleQuery.getResultList()).thenReturn(List.of());
        assertEquals(0, service.listerSalles().size());
    }

    @Test
    void creerModuleRefusePrerequisInexistant() {
        when(entityManager.find(Semestre.class, 3L)).thenReturn(semestre);
        when(entityManager.find(Module.class, 999L)).thenReturn(null);

        MetierException ex = assertThrows(MetierException.class, () -> service.creerModule(
                new ModuleRequest("X", "Test", 3, 1.0, false, 20, 3L, null, Set.of(999L))));
        assertEquals(MetierException.ErrorCode.BAD_REQUEST, ex.getErrorCode());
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
