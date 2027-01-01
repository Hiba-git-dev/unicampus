package ma.unicampus.core.integration;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.Persistence;
import ma.unicampus.core.api.dto.EtudiantSearchCriteria;
import ma.unicampus.core.domain.Adresse;
import ma.unicampus.core.domain.DossierAcademique;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etablissement;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.InscriptionPedagogique;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Personne;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.service.EtudiantService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.lang.reflect.Field;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class PostgresSchemaIT {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
            .withDatabaseName("core_it")
            .withUsername("unicampus")
            .withPassword("unicampus");

    private static EntityManagerFactory emf;

    @BeforeAll
    static void initEmf() {
        emf = Persistence.createEntityManagerFactory("testPU", Map.of(
                "jakarta.persistence.jdbc.driver", "org.postgresql.Driver",
                "jakarta.persistence.jdbc.url", postgres.getJdbcUrl(),
                "jakarta.persistence.jdbc.user", postgres.getUsername(),
                "jakarta.persistence.jdbc.password", postgres.getPassword()
        ));
    }

    @AfterAll
    static void closeEmf() {
        if (emf != null) {
            emf.close();
        }
    }

    @Test
    void persisteSchemaCompletExecuteNamedQueriesCriteriaEtVerifieVerrouOptimiste() throws Exception {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        Etablissement etab = new Etablissement("ENSAM", "ENSAM Meknès",
                new Adresse("Route Agouray", "Meknès", "50000", "Maroc"));
        em.persist(etab);

        Filiere filiere = new Filiere("INFO", "Informatique", etab);
        em.persist(filiere);

        Enseignant prof = new Enseignant("Hajji", "Tarik", LocalDate.of(1980, 1, 1),
                "CIN-PROF", "prof@unicampus.ma", "0600000001", "J2EE", "PES");
        em.persist(prof);

        Semestre semestre = new Semestre("S1-2026", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31),
                LocalDate.of(2026, 10, 15), filiere);
        em.persist(semestre);

        Module java1 = new Module("JAVA-1", "Java Bases", 6, 2.0, false, 30, semestre, prof);
        em.persist(java1);
        Module j2ee = new Module("J2EE-2", "Jakarta EE", 6, 2.0, true, 1, semestre, prof);
        j2ee.getPrerequis().add(java1);
        em.persist(j2ee);

        Etudiant etudiant = new Etudiant("Ali", "Sara", LocalDate.of(2002, 5, 10),
                "CIN-ETU-1", "sara@unicampus.ma", "0600000002", "CNE-IT-1", filiere, true);
        em.persist(etudiant);

        DossierAcademique dossier = new DossierAcademique(etudiant, "Ingénierie Logicielle", "2026", 60);
        em.persist(dossier);

        InscriptionPedagogique inscription = new InscriptionPedagogique(etudiant, java1, Instant.now());
        em.persist(inscription);

        em.getTransaction().commit();

        assertNotNull(etudiant.getDateCreation());
        assertEquals(1L, em.createNamedQuery(Personne.COUNT_BY_CIN, Long.class)
                .setParameter("cin", "CIN-ETU-1").getSingleResult());
        assertEquals(1L, em.createNamedQuery(Etudiant.COUNT_BY_CNE, Long.class)
                .setParameter("cne", "CNE-IT-1").getSingleResult());

        EtudiantService etudiantService = new EtudiantService();
        Field emField = EtudiantService.class.getDeclaredField("entityManager");
        emField.setAccessible(true);
        emField.set(etudiantService, em);

        EtudiantSearchCriteria criteria = new EtudiantSearchCriteria();
        criteria.setNom("ali");
        criteria.setPromotion("2026");
        criteria.setStatut(EtudiantSearchCriteria.StatutEtudiant.BOURSIER);
        var page = etudiantService.rechercher(criteria);
        assertEquals(1, page.getTotalElements());
        assertEquals("CNE-IT-1", page.getItems().get(0).getCne());

        // RM-07: Vérification du verrouillage optimiste @Version sur PostgreSQL 16
        EntityManager em1 = emf.createEntityManager();
        EntityManager em2 = emf.createEntityManager();
        em1.getTransaction().begin();
        em2.getTransaction().begin();

        Module m1 = em1.find(Module.class, j2ee.getId());
        Module m2 = em2.find(Module.class, j2ee.getId());
        m1.setPlacesOccupees(1);
        em1.getTransaction().commit();

        m2.setPlacesOccupees(1);
        assertThrows(Exception.class, () -> {
            em2.flush();
            em2.getTransaction().commit();
        });
        assertTrue(em2.getTransaction().isActive());
        em2.getTransaction().rollback();

        em1.close();
        em2.close();
        em.close();
    }
}
