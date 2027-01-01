package ma.unicampus.core.service;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.ConcurrencyManagement;
import jakarta.ejb.ConcurrencyManagementType;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Salle;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@Startup
@ConcurrencyManagement(ConcurrencyManagementType.BEAN)
public class ReferentielCache {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    private final Map<Long, String> filieresParId = new ConcurrentHashMap<>();
    private final Map<Long, String> sallesParId = new ConcurrentHashMap<>();

    @PostConstruct
    public void recharger() {
        Map<Long, String> nouvellesFilieres = new ConcurrentHashMap<>();
        entityManager.createQuery("SELECT f FROM Filiere f", Filiere.class)
                .getResultList()
                .forEach(f -> {
                    if (f.getId() != null) {
                        nouvellesFilieres.put(f.getId(), f.getCode());
                    }
                });

        Map<Long, String> nouvellesSalles = new ConcurrentHashMap<>();
        entityManager.createNamedQuery(Salle.FIND_ALL, Salle.class)
                .getResultList()
                .forEach(s -> {
                    if (s.getId() != null) {
                        nouvellesSalles.put(s.getId(), s.getCode());
                    }
                });

        filieresParId.clear();
        filieresParId.putAll(nouvellesFilieres);
        sallesParId.clear();
        sallesParId.putAll(nouvellesSalles);
    }

    public Map<Long, String> getFilieresParId() {
        return Collections.unmodifiableMap(filieresParId);
    }

    public Map<Long, String> getSallesParId() {
        return Collections.unmodifiableMap(sallesParId);
    }

    public void enregistrerFiliere(Long id, String code) {
        if (id != null && code != null) {
            filieresParId.put(id, code);
        }
    }

    public void enregistrerSalle(Long id, String code) {
        if (id != null && code != null) {
            sallesParId.put(id, code);
        }
    }
}
