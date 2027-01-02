package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.ExamenDtos.ExamenRequest;
import ma.unicampus.core.api.dto.ExamenDtos.ExamenResponse;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Examen;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Salle;

import java.util.List;

@Stateless
@RolesAllowed({"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE", "ENSEIGNANT", "ETUDIANT"})
public class ExamenService {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @EJB
    private EvenementMetierPublisher eventPublisher;

    @RolesAllowed({"RESPONSABLE_FILIERE", "SCOLARITE"})
    @jakarta.interceptor.Interceptors(ma.unicampus.core.security.Audit.class)
    public ExamenResponse planifier(ExamenRequest request) {
        if (!request.dateFin().isAfter(request.dateDebut())) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "L’heure de fin de l’examen doit être postérieure à l’heure de début."
            );
        }

        Module module = entityManager.find(Module.class, request.moduleId());
        if (module == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le module demandé n’existe pas.");
        }
        Salle salle = entityManager.find(Salle.class, request.salleId());
        if (salle == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "La salle demandée n’existe pas.");
        }
        Enseignant surveillant = entityManager.find(Enseignant.class, request.surveillantId());
        if (surveillant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le surveillant demandé n’existe pas.");
        }

        long conflitsSalle = entityManager.createNamedQuery(Examen.COUNT_CONFLITS_SALLE, Long.class)
                .setParameter("salleId", request.salleId())
                .setParameter("debut", request.dateDebut())
                .setParameter("fin", request.dateFin())
                .getSingleResult();
        if (conflitsSalle > 0) {
            throw new MetierException(MetierException.ErrorCode.CONFLICT, "Conflit de salle pour cet examen.");
        }

        long conflitsSurveillant = entityManager.createNamedQuery(Examen.COUNT_CONFLITS_SURVEILLANT, Long.class)
                .setParameter("surveillantId", request.surveillantId())
                .setParameter("debut", request.dateDebut())
                .setParameter("fin", request.dateFin())
                .getSingleResult();
        if (conflitsSurveillant > 0) {
            throw new MetierException(MetierException.ErrorCode.CONFLICT, "Le surveillant est déjà affecté sur ce créneau.");
        }

        Examen examen = new Examen(module, request.session(), salle, surveillant,
                request.dateDebut(), request.dateFin());
        entityManager.persist(examen);
        entityManager.flush();

        if (eventPublisher != null) {
            eventPublisher.publier(
                    "EXAMEN_PLANIFIE",
                    "{\"examenId\":" + examen.getId()
                            + ",\"moduleId\":" + module.getId()
                            + ",\"session\":\"" + request.session()
                            + "\",\"dateDebut\":\"" + request.dateDebut() + "\"}"
            );
        }

        return versResponse(examen);
    }

    public List<ExamenResponse> listerParModule(Long moduleId) {
        return entityManager.createNamedQuery(Examen.FIND_BY_MODULE, Examen.class)
                .setParameter("moduleId", moduleId)
                .getResultList()
                .stream()
                .map(this::versResponse)
                .toList();
    }

    private ExamenResponse versResponse(Examen e) {
        return new ExamenResponse(
                e.getId(), e.getModule().getId(), e.getModule().getCode(),
                e.getSession(), e.getSalle().getId(), e.getSalle().getCode(),
                e.getSurveillant().getId(), e.getDateDebut(), e.getDateFin()
        );
    }
}
