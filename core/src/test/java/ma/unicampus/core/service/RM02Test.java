package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionRequest;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionResponse;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.InscriptionPedagogique;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.validation.ForcageValideValidator;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RM02Test {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EvenementMetierPublisher eventPublisher;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Long> moduleIdsQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Number> creditsQuery;

    @InjectMocks
    private InscriptionService service;

    private Etudiant etudiant;
    private Module moduleAvance;

    @BeforeEach
    void setup() throws Exception {
        Filiere filiere = new Filiere("INFO", "Informatique");
        Semestre semestre = new Semestre("S2", 2, "2026-2027",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 6, 30), null, filiere);
        Enseignant enseignant = new Enseignant("Hajji", "Tarik", LocalDate.of(1980, 1, 1),
                "EE1", "prof@example.com", "06", "J2EE", "PES");
        setId(enseignant, 77L);

        Module prerequis = new Module("JAVA-1", "Java Bases", 6, 1.0, false, 30, semestre, enseignant);
        setId(prerequis, 100L);
        moduleAvance = new Module("J2EE-2", "J2EE Avancé", 6, 2.0, false, 30, semestre, enseignant);
        setId(moduleAvance, 200L);
        moduleAvance.getPrerequis().add(prerequis);

        etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "AB123", "sara@example.com", "06", "CNE123", filiere, false);
        setId(etudiant, 5L);
    }

    @Test
    void bloqueInscriptionSiPrerequisNonValides() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 200L)).thenReturn(moduleAvance);
        when(entityManager.createNamedQuery(InscriptionPedagogique.FIND_VALIDES_MODULE_IDS, Long.class))
                .thenReturn(moduleIdsQuery);
        when(moduleIdsQuery.setParameter("etudiantId", 5L)).thenReturn(moduleIdsQuery);
        when(moduleIdsQuery.getResultList()).thenReturn(List.of());

        MetierException ex = assertThrows(MetierException.class,
                () -> service.inscrire(new InscriptionRequest(5L, 200L, false, null), Instant.now()));
        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("JAVA-1"));
    }

    @Test
    void autoriseForcageParResponsableAvecJustificationEtAlerteJms() {
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 200L)).thenReturn(moduleAvance);
        when(entityManager.createNamedQuery(InscriptionPedagogique.FIND_VALIDES_MODULE_IDS, Long.class))
                .thenReturn(moduleIdsQuery);
        when(moduleIdsQuery.setParameter("etudiantId", 5L)).thenReturn(moduleIdsQuery);
        when(moduleIdsQuery.getResultList()).thenReturn(List.of());
        when(entityManager.createNamedQuery(InscriptionPedagogique.SUM_CREDITS_ACTIFS_SEMESTRE, Number.class))
                .thenReturn(creditsQuery);
        when(creditsQuery.setParameter("etudiantId", 5L)).thenReturn(creditsQuery);
        when(creditsQuery.setParameter(eq("semestreId"), eq(moduleAvance.getSemestre().getId())))
                .thenReturn(creditsQuery);
        when(creditsQuery.getSingleResult()).thenReturn(12);

        String justification = "Validation par équivalence de l’établissement précédent.";
        InscriptionResponse res = service.inscrire(
                new InscriptionRequest(5L, 200L, true, justification), Instant.now());

        assertTrue(res.forceeParResponsable());
        assertEquals(justification, res.justificationForcage());
        verify(eventPublisher).publier(eq("PREREQUIS_FORCE"), contains("\"enseignantId\":77"));
        verify(eventPublisher).publier(eq("PREREQUIS_FORCE"), contains("\"destinataire\":\"prof@example.com\""));
    }

    @Test
    void validateurPersonnaliseExigeJustificationPourForcage() {
        ForcageValideValidator validator = new ForcageValideValidator();
        assertTrue(validator.isValid(new InscriptionRequest(5L, 200L, false, null), null));
        assertFalse(validator.isValid(new InscriptionRequest(5L, 200L, true, "court"), null));
        assertFalse(validator.isValid(new InscriptionRequest(5L, 200L, true, "   "), null));
        assertTrue(validator.isValid(new InscriptionRequest(5L, 200L, true, "Équivalence vérifiée par le jury."), null));
    }

    @Test
    void bloqueDepassementPlafond36CreditsSemestre() {
        moduleAvance.getPrerequis().clear();
        when(entityManager.find(Etudiant.class, 5L)).thenReturn(etudiant);
        when(entityManager.find(Module.class, 200L)).thenReturn(moduleAvance);
        when(entityManager.createNamedQuery(InscriptionPedagogique.SUM_CREDITS_ACTIFS_SEMESTRE, Number.class))
                .thenReturn(creditsQuery);
        when(creditsQuery.setParameter("etudiantId", 5L)).thenReturn(creditsQuery);
        when(creditsQuery.setParameter(eq("semestreId"), eq(moduleAvance.getSemestre().getId())))
                .thenReturn(creditsQuery);
        when(creditsQuery.getSingleResult()).thenReturn(33);

        MetierException ex = assertThrows(MetierException.class,
                () -> service.inscrire(new InscriptionRequest(5L, 200L, false, null), Instant.now()));
        assertEquals(MetierException.ErrorCode.CONFLICT, ex.getErrorCode());
        assertTrue(ex.getMessage().contains("36"));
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
