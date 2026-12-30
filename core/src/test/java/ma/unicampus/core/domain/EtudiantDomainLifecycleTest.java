package ma.unicampus.core.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EtudiantDomainLifecycleTest {

    @Test
    void prePersistEtPreUpdateRenseignentLesDates() throws InterruptedException {
        Filiere filiere = new Filiere("INFO", "Informatique");
        Etudiant etudiant = new Etudiant(
                "Ali",
                "Sara",
                LocalDate.of(2002, 5, 10),
                "AB123",
                "sara@example.com",
                "0600000000",
                "CNE123",
                filiere,
                true
        );

        etudiant.onCreate();
        assertNotNull(etudiant.getDateCreation());
        assertNotNull(etudiant.getDateModification());
        assertEquals(etudiant.getDateCreation(), etudiant.getDateModification());

        Thread.sleep(5);
        etudiant.onUpdate();
        assertTrue(!etudiant.getDateModification().isBefore(etudiant.getDateCreation()));
    }
}
