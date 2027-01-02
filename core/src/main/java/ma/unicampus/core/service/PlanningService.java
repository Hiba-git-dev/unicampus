package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.CatalogueDtos.SeanceRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SeanceResponse;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Groupe;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Salle;
import ma.unicampus.core.domain.Seance;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Stateless
@RolesAllowed({"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE", "ENSEIGNANT", "ETUDIANT"})
public class PlanningService {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @RolesAllowed({"RESPONSABLE_FILIERE", "SCOLARITE"})
    @jakarta.interceptor.Interceptors(ma.unicampus.core.security.Audit.class)
    public SeanceResponse planifierSeance(SeanceRequest request) {
        if (!request.dateFin().isAfter(request.dateDebut())) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "L’heure de fin de la séance doit être postérieure à l’heure de début."
            );
        }

        Module module = entityManager.find(Module.class, request.moduleId());
        if (module == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le module demandé n’existe pas.");
        }
        Enseignant enseignant = entityManager.find(Enseignant.class, request.enseignantId());
        if (enseignant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’enseignant demandé n’existe pas.");
        }
        Groupe groupe = entityManager.find(Groupe.class, request.groupeId());
        if (groupe == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le groupe demandé n’existe pas.");
        }
        Salle salle = entityManager.find(Salle.class, request.salleId());
        if (salle == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "La salle demandée n’existe pas.");
        }

        if (salle.getCapacite() < groupe.getCapacite()) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "La capacité de la salle est insuffisante pour ce groupe."
            );
        }

        if (compterConflits(Seance.COUNT_CONFLITS_SALLE, "salleId", request.salleId(),
                request.dateDebut(), request.dateFin()) > 0) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Conflit de salle : une autre séance occupe déjà cette salle sur ce créneau."
            );
        }
        if (compterConflits(Seance.COUNT_CONFLITS_ENSEIGNANT, "enseignantId", request.enseignantId(),
                request.dateDebut(), request.dateFin()) > 0) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Conflit d’enseignant : l’enseignant a déjà une séance sur ce créneau."
            );
        }
        if (compterConflits(Seance.COUNT_CONFLITS_GROUPE, "groupeId", request.groupeId(),
                request.dateDebut(), request.dateFin()) > 0) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Conflit de groupe : le groupe a déjà une séance sur ce créneau."
            );
        }

        verifierPlafondHoraireEnseignant(enseignant, request.dateDebut(), request.dateFin());

        Seance seance = new Seance(module, enseignant, groupe, salle, request.type(),
                request.dateDebut(), request.dateFin());
        entityManager.persist(seance);
        entityManager.flush();
        return versResponse(seance);
    }

    public List<SeanceResponse> listerSeancesParGroupe(Long groupeId) {
        return entityManager.createNamedQuery(Seance.FIND_BY_GROUPE, Seance.class)
                .setParameter("groupeId", groupeId)
                .getResultList()
                .stream()
                .map(this::versResponse)
                .toList();
    }

    private void verifierPlafondHoraireEnseignant(Enseignant enseignant, LocalDateTime debut, LocalDateTime fin) {
        LocalDateTime debutSemaine = debut.toLocalDate()
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay();
        LocalDateTime finSemaine = debutSemaine.plusDays(7);

        List<Seance> existantes = entityManager
                .createNamedQuery(Seance.FIND_BY_ENSEIGNANT_PERIODE, Seance.class)
                .setParameter("enseignantId", enseignant.getId())
                .setParameter("debut", debutSemaine)
                .setParameter("fin", finSemaine)
                .getResultList();

        long minutesExistantes = existantes.stream()
                .mapToLong(Seance::getDureeMinutes)
                .sum();
        long minutesNouvelleSeance = Duration.between(debut, fin).toMinutes();
        long maxMinutes = enseignant.getVolumeHoraireMaxHebdo() * 60L;

        if (minutesExistantes + minutesNouvelleSeance > maxMinutes) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Charge horaire dépassée : un enseignant ne peut pas dépasser "
                            + enseignant.getVolumeHoraireMaxHebdo() + " h par semaine (RM-06)."
            );
        }
    }

    private long compterConflits(String namedQuery, String paramId, Long id,
                                 LocalDateTime debut, LocalDateTime fin) {
        return entityManager.createNamedQuery(namedQuery, Long.class)
                .setParameter(paramId, id)
                .setParameter("debut", debut)
                .setParameter("fin", fin)
                .getSingleResult();
    }

    private SeanceResponse versResponse(Seance s) {
        return new SeanceResponse(
                s.getId(),
                s.getModule().getId(),
                s.getModule().getCode(),
                s.getEnseignant().getId(),
                s.getGroupe().getId(),
                s.getGroupe().getCode(),
                s.getSalle().getId(),
                s.getSalle().getCode(),
                s.getType(),
                s.getDateDebut(),
                s.getDateFin()
        );
    }
}
