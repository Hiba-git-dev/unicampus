package ma.unicampus.core.service;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.DependsOn;
import jakarta.ejb.EJB;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.domain.*;
import ma.unicampus.core.domain.Module;

import java.time.Instant;
import java.time.LocalDate;

@Singleton
@Startup
@DependsOn("ReferentielCache")
public class Demonstration {
    @PersistenceContext(unitName = "corePU") EntityManager em;
    @EJB ReferentielCache cache;

    @PostConstruct
    public void charger() {
        if (!"true".equals(System.getenv("DEMO_DATA"))
                || em.createQuery("select count(p) from Personne p", Long.class).getSingleResult() != 0) return;
        Filiere[] filieres = new Filiere[4];
        for (int i = 0; i < 4; i++) {
            Etablissement site = new Etablissement("E" + (i + 1), "Établissement " + (i + 1), null);
            em.persist(site);
            filieres[i] = new Filiere("F" + (i + 1), "Filière " + (i + 1), site);
            em.persist(filieres[i]);
            cache.enregistrerFiliere(filieres[i].getId(), filieres[i].getCode());
        }
        Etudiant premier = null;
        for (int i = 1; i <= 500; i++) {
            var e = new Etudiant("Démo", "Étudiant " + i, LocalDate.of(2005, 1, 1), "CIN-E" + i,
                    "etudiant" + i + "@unicampus.test", null, "CNE" + i, filieres[(i - 1) % 4], i % 5 == 0);
            em.persist(e);
            if (i == 1) premier = e;
        }
        em.persist(new DossierAcademique(premier, "Informatique", "2026", 0));
        Enseignant titulaire = null;
        for (int i = 1; i <= 30; i++) {
            var prof = new Enseignant("Démo", "Enseignant " + i, LocalDate.of(1980, 1, 1), "CIN-P" + i,
                    "prof" + i + "@unicampus.test", null, "Informatique", "PES");
            em.persist(prof);
            if (i == 1) titulaire = prof;
        }
        var semestre = new Semestre("S1", 1, "2026-2027", LocalDate.of(2026, 9, 1),
                LocalDate.of(2027, 2, 1), LocalDate.of(2026, 10, 1), filieres[0]);
        em.persist(semestre);
        var module = new Module("JEE", "Jakarta EE", 6, 2, false, 30, semestre, titulaire);
        module.setPlacesOccupees(1);
        em.persist(module);
        var inscription = new InscriptionPedagogique(premier, module, Instant.now());
        inscription.setStatut(StatutInscription.VALIDEE);
        inscription.setDateValidation(Instant.now());
        em.persist(inscription);
    }
}
