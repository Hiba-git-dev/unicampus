package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.domain.Adresse;
import ma.unicampus.core.domain.Etablissement;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Salle;
import ma.unicampus.core.domain.TypeSalle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferentielCacheTest {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Filiere> filiereQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<Salle> salleQuery;

    @InjectMocks
    private ReferentielCache cache;

    @Test
    void rechargeEtEnregistreLesReferentiels() throws Exception {
        Filiere filiere = new Filiere("INFO", "Informatique");
        setId(filiere, 1L);
        Etablissement etab = new Etablissement("ENSAM", "ENSAM", new Adresse("R", "M", "50000", "MA"));
        Salle salle = new Salle("A1", "Amphi 1", 100, TypeSalle.AMPHI, etab);
        setId(salle, 2L);

        when(entityManager.createQuery("SELECT f FROM Filiere f", Filiere.class)).thenReturn(filiereQuery);
        when(filiereQuery.getResultList()).thenReturn(List.of(filiere));
        when(entityManager.createNamedQuery(Salle.FIND_ALL, Salle.class)).thenReturn(salleQuery);
        when(salleQuery.getResultList()).thenReturn(List.of(salle));

        cache.recharger();
        assertEquals("INFO", cache.getFilieresParId().get(1L));
        assertEquals("A1", cache.getSallesParId().get(2L));

        cache.enregistrerFiliere(3L, "MATH");
        cache.enregistrerSalle(4L, "B2");
        assertEquals("MATH", cache.getFilieresParId().get(3L));
        assertEquals("B2", cache.getSallesParId().get(4L));
    }

    private static void setId(Object entity, Long id) throws Exception {
        Field f = entity.getClass().getDeclaredField("id");
        f.setAccessible(true);
        f.set(entity, id);
    }
}
