package ma.unicampus.core.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.api.dto.InscriptionDtos.InscriptionResponse;
import ma.unicampus.core.domain.EntreeListeAttente;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.InscriptionPedagogique;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Semestre;
import ma.unicampus.core.domain.StatutInscription;
import ma.unicampus.core.domain.StatutListeAttente;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockMakers;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RM01Test {

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EntityManager entityManager;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private EvenementMetierPublisher eventPublisher;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<InscriptionPedagogique> inscriptionQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<EntreeListeAttente> attenteQuery;

    @Mock(mockMaker = MockMakers.SUBCLASS)
    private TypedQuery<EntreeListeAttente> candidatQuery;

    @InjectMocks
    private InscriptionService service;

    private Module module;
    private Etudiant etudiant1;
    private Etudiant etudiant2;
    private Etudiant etudiant3;

    @BeforeEach
    void setup() throws Exception {
        Filiere filiere = new Filiere("INFO", "Informatique");
        Semestre semestre = new Semestre("S1", 1, "2026-2027",
                LocalDate.of(2026, 9, 15), LocalDate.of(2027, 1, 31), null, filiere);
        module = new Module("OPT-IA", "IA Optionnelle", 6, 1.0, true, 1, semestre, null);
        module.setPlacesOccupees(1);
        setId(module, 10L);

        etudiant1 = creerEtudiant(1L, "A", "CNE1", "CIN1", "a@example.com", filiere);
        etudiant2 = creerEtudiant(2L, "B", "CNE2", "CIN2", "b@example.com", filiere);
        etudiant3 = creerEtudiant(3L, "C", "CNE3", "CIN3", "c@example.com", filiere);
    }

    @Test
    void liberePlaceApres48hEtProposeAuPremierEnAttenteAvec24hPourAccepter() throws Exception {
        Instant maintenant = Instant.parse("2026-10-10T12:00:00Z");
        InscriptionPedagogique reservationExpiree = new InscriptionPedagogique(
                etudiant1, module, maintenant.minus(Duration.ofHours(49)));
        EntreeListeAttente premier = new EntreeListeAttente(
                etudiant2, module, maintenant.minus(Duration.ofHours(10)));
        setId(premier, 50L);

        when(entityManager.createNamedQuery(
                InscriptionPedagogique.FIND_RESERVATIONS_EXPIREES, InscriptionPedagogique.class))
                .thenReturn(inscriptionQuery);
        when(inscriptionQuery.setParameter(eq("limite"), eq(maintenant.minus(Duration.ofHours(48)))))
                .thenReturn(inscriptionQuery);
        when(inscriptionQuery.getResultList()).thenReturn(List.of(reservationExpiree));

        when(entityManager.createNamedQuery(
                EntreeListeAttente.FIND_PROPOSITIONS_EXPIREES, EntreeListeAttente.class))
                .thenReturn(attenteQuery);
        when(attenteQuery.setParameter("maintenant", maintenant)).thenReturn(attenteQuery);
        when(attenteQuery.getResultList()).thenReturn(List.of());

        when(entityManager.createNamedQuery(
                EntreeListeAttente.FIND_PREMIER_EN_ATTENTE, EntreeListeAttente.class))
                .thenReturn(candidatQuery);
        when(candidatQuery.setParameter("moduleId", 10L)).thenReturn(candidatQuery);
        when(candidatQuery.setMaxResults(1)).thenReturn(candidatQuery);
        when(candidatQuery.getResultList()).thenReturn(List.of(premier));

        InscriptionService.ResultatExpirations res = service.traiterExpirations(maintenant);

        assertEquals(1, res.reservationsLiberees());
        assertEquals(0, res.propositionsExpirees());
        assertEquals(1, res.nouvellesPropositions());
        assertEquals(StatutInscription.LIBEREE, reservationExpiree.getStatut());
        assertEquals(0, module.getPlacesOccupees());
        assertEquals(StatutListeAttente.PROPOSEE, premier.getStatut());
        assertEquals(maintenant.plus(Duration.ofHours(24)), premier.getDateExpiration());
        verify(eventPublisher).publier(eq("PLACE_PROPOSEE"), contains("\"etudiantId\":2"));
    }

    @Test
    void passeAuSuivantSiProposition24hExpireEtRefuseAcceptationTardive() throws Exception {
        Instant maintenant = Instant.parse("2026-10-12T12:00:00Z");
        EntreeListeAttente propositionExpiree = new EntreeListeAttente(
                etudiant2, module, maintenant.minus(Duration.ofHours(40)));
        propositionExpiree.setStatut(StatutListeAttente.PROPOSEE);
        propositionExpiree.setDateProposition(maintenant.minus(Duration.ofHours(25)));
        propositionExpiree.setDateExpiration(maintenant.minus(Duration.ofHours(1)));
        setId(propositionExpiree, 50L);

        EntreeListeAttente suivant = new EntreeListeAttente(
                etudiant3, module, maintenant.minus(Duration.ofHours(30)));
        setId(suivant, 51L);

        when(entityManager.find(EntreeListeAttente.class, 50L)).thenReturn(propositionExpiree);
        MetierException tardive = assertThrows(MetierException.class,
                () -> service.accepterProposition(50L, maintenant));
        assertEquals(MetierException.ErrorCode.CONFLICT, tardive.getErrorCode());

        when(entityManager.createNamedQuery(
                InscriptionPedagogique.FIND_RESERVATIONS_EXPIREES, InscriptionPedagogique.class))
                .thenReturn(inscriptionQuery);
        when(inscriptionQuery.setParameter(eq("limite"), eq(maintenant.minus(Duration.ofHours(48)))))
                .thenReturn(inscriptionQuery);
        when(inscriptionQuery.getResultList()).thenReturn(List.of());

        when(entityManager.createNamedQuery(
                EntreeListeAttente.FIND_PROPOSITIONS_EXPIREES, EntreeListeAttente.class))
                .thenReturn(attenteQuery);
        when(attenteQuery.setParameter("maintenant", maintenant)).thenReturn(attenteQuery);
        when(attenteQuery.getResultList()).thenReturn(List.of(propositionExpiree));

        when(entityManager.createNamedQuery(
                EntreeListeAttente.FIND_PREMIER_EN_ATTENTE, EntreeListeAttente.class))
                .thenReturn(candidatQuery);
        when(candidatQuery.setParameter("moduleId", 10L)).thenReturn(candidatQuery);
        when(candidatQuery.setMaxResults(1)).thenReturn(candidatQuery);
        when(candidatQuery.getResultList()).thenReturn(List.of(suivant));

        InscriptionService.ResultatExpirations res = service.traiterExpirations(maintenant);
        assertEquals(1, res.propositionsExpirees());
        assertEquals(1, res.nouvellesPropositions());
        assertEquals(StatutListeAttente.EXPIREE, propositionExpiree.getStatut());
        assertEquals(StatutListeAttente.PROPOSEE, suivant.getStatut());

        when(entityManager.find(EntreeListeAttente.class, 51L)).thenReturn(suivant);
        module.setPlacesOccupees(0);
        InscriptionResponse acceptee = service.accepterProposition(51L, maintenant.plus(Duration.ofHours(2)));
        assertEquals(StatutInscription.VALIDEE, acceptee.statut());
        assertEquals(StatutListeAttente.ACCEPTEE, suivant.getStatut());
        assertEquals(1, module.getPlacesOccupees());
    }

    private Etudiant creerEtudiant(Long id, String nom, String cne, String cin, String email, Filiere filiere)
            throws Exception {
        Etudiant e = new Etudiant(nom, "Test", LocalDate.of(2002, 1, 1),
                cin, email, "06", cne, filiere, false);
        setId(e, id);
        return e;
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
