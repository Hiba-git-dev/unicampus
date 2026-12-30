package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.CatalogueDtos.SeanceRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SeanceResponse;
import ma.unicampus.core.domain.Adresse;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etablissement;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Groupe;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Salle;
import ma.unicampus.core.domain.Seance;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.domain.TypeSalle;
import ma.unicampus.core.domain.TypeSeance;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanningServiceTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Long> countQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Seance> seanceQuery;

    @InjectMocks
    private PlanningService service;

    private Module module;
    private Enseignant enseignant;
    private Groupe groupe;
    private Salle salle;
    private SeanceRequest request;

    @BeforeEach
    void setup() throws Exception {
        Etablissement etab = new Etablissement("ENSAM", "ENSAM", new Adresse("R", "Meknès", "50000", "MA"));
        Filiere filiere = new Filiere("INFO", "Informatique", etab);
        Semestre semestre = new Semestre("S1", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31), null, filiere);
        enseignant = new Enseignant("Hajji", "Tarik", LocalDate.of(1980, 1, 1),
                "EE111", "prof@example.com", "06", "J2EE", "PES");
        setId(enseignant, 10L);
        module = new Module("J2EE", "Java EE", 6, 2.0, false, 40, semestre, enseignant);
        setId(module, 20L);
        groupe = new Groupe("G1", "Groupe 1", 30, semestre);
        setId(groupe, 30L);
        salle = new Salle("S101", "Salle 101", 40, TypeSalle.COURS, etab);
        setId(salle, 40L);

        request = new SeanceRequest(
                20L, 10L, 30L, 40L, TypeSeance.CM,
                LocalDateTime.of(2026, 10, 5, 8, 30),
                LocalDateTime.of(2026, 10, 5, 10, 30)
        );
    }

    @Test
    void planifierSeanceReussitSansConflit() {
        mockEntites();
        mockConflits(0, 0, 0);
        when(entityManager.createNamedQuery(Seance.FIND_BY_ENSEIGNANT_PERIODE, Seance.class))
                .thenReturn(seanceQuery);
        when(seanceQuery.setParameter(anyString(), any())).thenReturn(seanceQuery);
        when(seanceQuery.getResultList()).thenReturn(List.of());

        SeanceResponse res = service.planifierSeance(request);

        assertEquals("J2EE", res.moduleCode());
        assertEquals("S101", res.salleCode());
        verify(entityManager).persist(any(Seance.class));
        verify(entityManager).flush();
    }

    @Test
    void refuseDatesInvalides() {
        SeanceRequest invalide = new SeanceRequest(20L, 10L, 30L, 40L, TypeSeance.CM,
                LocalDateTime.of(2026, 10, 5, 10, 30),
                LocalDateTime.of(2026, 10, 5, 8, 30));
        MetierException ex = assertThrows(MetierException.class, () -> service.planifierSeance(invalide));
        assertEquals(MetierException.ErrorCode.BAD_REQUEST, ex.getErrorCode());
    }

    @Test
    void refuseCapaciteSalleInsuffisante() {
        salle = new Salle("PETITE", "Petite salle", 10, TypeSalle.TD,
                salle.getEtablissement());
        mockEntites();
        MetierException ex = assertThrows(MetierException.class, () -> service.planifierSeance(request));
        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("capacité"));
    }

    @Test
    void refuseConflitSalle() {
        mockEntites();
        mockConflits(1);
        MetierException ex = assertThrows(MetierException.class, () -> service.planifierSeance(request));
        assertTrue(ex.getMessage().contains("salle"));
    }

    @Test
    void refuseConflitEnseignant() {
        mockEntites();
        mockConflits(0, 1);
        MetierException ex = assertThrows(MetierException.class, () -> service.planifierSeance(request));
        assertTrue(ex.getMessage().contains("enseignant"));
    }

    @Test
    void refuseConflitGroupe() {
        mockEntites();
        mockConflits(0, 0, 1);
        MetierException ex = assertThrows(MetierException.class, () -> service.planifierSeance(request));
        assertTrue(ex.getMessage().contains("groupe"));
    }

    @Test
    void refuseDepassement24HeuresHebdoEnseignant() {
        mockEntites();
        mockConflits(0, 0, 0);

        Seance longue1 = new Seance(module, enseignant, groupe, salle, TypeSeance.CM,
                LocalDateTime.of(2026, 10, 6, 8, 0),
                LocalDateTime.of(2026, 10, 6, 20, 0));
        Seance longue2 = new Seance(module, enseignant, groupe, salle, TypeSeance.CM,
                LocalDateTime.of(2026, 10, 7, 8, 0),
                LocalDateTime.of(2026, 10, 7, 19, 0));

        when(entityManager.createNamedQuery(Seance.FIND_BY_ENSEIGNANT_PERIODE, Seance.class))
                .thenReturn(seanceQuery);
        when(seanceQuery.setParameter(anyString(), any())).thenReturn(seanceQuery);
        when(seanceQuery.getResultList()).thenReturn(List.of(longue1, longue2));

        MetierException ex = assertThrows(MetierException.class, () -> service.planifierSeance(request));
        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("RM-06"));
    }

    private void mockEntites() {
        when(entityManager.find(Module.class, 20L)).thenReturn(module);
        when(entityManager.find(Enseignant.class, 10L)).thenReturn(enseignant);
        when(entityManager.find(Groupe.class, 30L)).thenReturn(groupe);
        when(entityManager.find(Salle.class, 40L)).thenReturn(salle);
    }

    private void mockConflits(long... resultats) {
        when(entityManager.createNamedQuery(anyString(), eq(Long.class))).thenReturn(countQuery);
        when(countQuery.setParameter(anyString(), any())).thenReturn(countQuery);
        int[] i = {0};
        when(countQuery.getSingleResult()).thenAnswer(inv -> resultats[i[0]++]);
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
