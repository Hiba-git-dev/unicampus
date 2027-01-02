package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.EvenementHistoriqueRequest;
import ma.unicampus.core.api.dto.EvenementHistoriqueResponse;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.EvenementHistorique;
import ma.unicampus.core.domain.TypeEvenementHistorique;

import java.time.Instant;
import java.util.List;

@Stateless
@RolesAllowed({"SCOLARITE"})
@Interceptors(Audit.class)
public class HistoriqueService {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    public EvenementHistoriqueResponse enregistrer(Long etudiantId, EvenementHistoriqueRequest request) {
        Etudiant etudiant = entityManager.find(Etudiant.class, etudiantId);
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }

        Instant date = request.getDateEvenement() != null ? request.getDateEvenement() : Instant.now();
        EvenementHistorique evenement = new EvenementHistorique(
                etudiant,
                request.getType(),
                request.getTitre(),
                request.getDescription(),
                date,
                request.getReferenceSource()
        );
        entityManager.persist(evenement);
        entityManager.flush();
        return versResponse(evenement);
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
    public List<EvenementHistoriqueResponse> lister(Long etudiantId, TypeEvenementHistorique type) {
        if (entityManager.find(Etudiant.class, etudiantId) == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }

        List<EvenementHistorique> evenements;
        if (type == null) {
            evenements = entityManager.createNamedQuery(
                            EvenementHistorique.FIND_BY_ETUDIANT_ID,
                            EvenementHistorique.class
                    )
                    .setParameter("etudiantId", etudiantId)
                    .getResultList();
        } else {
            evenements = entityManager.createNamedQuery(
                            EvenementHistorique.FIND_BY_ETUDIANT_ID_AND_TYPE,
                            EvenementHistorique.class
                    )
                    .setParameter("etudiantId", etudiantId)
                    .setParameter("type", type)
                    .getResultList();
        }
        return evenements.stream().map(this::versResponse).toList();
    }

    private EvenementHistoriqueResponse versResponse(EvenementHistorique evenement) {
        EvenementHistoriqueResponse response = new EvenementHistoriqueResponse();
        response.setId(evenement.getId());
        response.setEtudiantId(evenement.getEtudiant().getId());
        response.setType(evenement.getType());
        response.setTitre(evenement.getTitre());
        response.setDescription(evenement.getDescription());
        response.setDateEvenement(evenement.getDateEvenement());
        response.setReferenceSource(evenement.getReferenceSource());
        return response;
    }
}
