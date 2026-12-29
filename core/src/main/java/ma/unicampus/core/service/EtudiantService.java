package ma.unicampus.core.service;

import jakarta.ejb.ApplicationException;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Personne;

@Stateless
public class EtudiantService {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    public EtudiantResponse creer(EtudiantRequest request) {
        verifierUnicite(request, null);
        Filiere filiere = trouverFiliere(request.getFiliereId());

        Etudiant etudiant = new Etudiant(
                request.getNom(),
                request.getPrenom(),
                request.getDateNaissance(),
                request.getCin(),
                request.getEmail(),
                request.getTelephone(),
                request.getCne(),
                filiere,
                request.isBoursier()
        );

        entityManager.persist(etudiant);
        entityManager.flush();
        return versResponse(etudiant);
    }

    public EtudiantResponse modifier(Long id, EtudiantRequest request) {
        Etudiant etudiant = trouverEtudiant(id);
        if (etudiant.isArchive()) {
            throw new EtudiantServiceException(
                    ErrorType.CONFLICT,
                    "Un étudiant archivé ne peut pas être modifié."
            );
        }

        verifierUnicite(request, id);
        Filiere filiere = trouverFiliere(request.getFiliereId());

        etudiant.setNom(request.getNom());
        etudiant.setPrenom(request.getPrenom());
        etudiant.setDateNaissance(request.getDateNaissance());
        etudiant.setCin(request.getCin());
        etudiant.setEmail(request.getEmail());
        etudiant.setTelephone(request.getTelephone());
        etudiant.setCne(request.getCne());
        etudiant.setFiliere(filiere);
        etudiant.setBoursier(request.isBoursier());

        entityManager.flush();
        return versResponse(etudiant);
    }

    public EtudiantResponse archiver(Long id) {
        Etudiant etudiant = trouverEtudiant(id);
        etudiant.setArchive(true);
        entityManager.flush();
        return versResponse(etudiant);
    }

    private void verifierUnicite(EtudiantRequest request, Long etudiantId) {
        if (existePersonneAvec("cin", request.getCin(), etudiantId)) {
            throw new EtudiantServiceException(
                    ErrorType.CONFLICT,
                    "Le CIN est déjà utilisé par une autre personne."
            );
        }
        if (existeEtudiantAvecCne(request.getCne(), etudiantId)) {
            throw new EtudiantServiceException(
                    ErrorType.CONFLICT,
                    "Le CNE est déjà utilisé par un autre étudiant."
            );
        }
        if (existePersonneAvec("email", request.getEmail(), etudiantId)) {
            throw new EtudiantServiceException(
                    ErrorType.CONFLICT,
                    "L’adresse email est déjà utilisée par une autre personne."
            );
        }
    }

    private boolean existePersonneAvec(String champ, String valeur, Long etudiantId) {
        String jpql = "SELECT COUNT(p) FROM Personne p WHERE p." + champ + " = :valeur";
        if (etudiantId != null) {
            jpql += " AND p.id <> :id";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("valeur", valeur);
        if (etudiantId != null) {
            query.setParameter("id", etudiantId);
        }
        return query.getSingleResult() > 0;
    }

    private boolean existeEtudiantAvecCne(String cne, Long etudiantId) {
        String jpql = "SELECT COUNT(e) FROM Etudiant e WHERE e.cne = :cne";
        if (etudiantId != null) {
            jpql += " AND e.id <> :id";
        }

        var query = entityManager.createQuery(jpql, Long.class)
                .setParameter("cne", cne);
        if (etudiantId != null) {
            query.setParameter("id", etudiantId);
        }
        return query.getSingleResult() > 0;
    }

    private Filiere trouverFiliere(Long filiereId) {
        Filiere filiere = entityManager.find(Filiere.class, filiereId);
        if (filiere == null) {
            throw new EtudiantServiceException(
                    ErrorType.INVALID_FILIERE,
                    "La filière demandée n’existe pas."
            );
        }
        return filiere;
    }

    private Etudiant trouverEtudiant(Long id) {
        Etudiant etudiant = entityManager.find(Etudiant.class, id);
        if (etudiant == null) {
            throw new EtudiantServiceException(
                    ErrorType.NOT_FOUND,
                    "L’étudiant demandé n’existe pas."
            );
        }
        return etudiant;
    }

    private EtudiantResponse versResponse(Etudiant etudiant) {
        EtudiantResponse response = new EtudiantResponse();
        response.setId(etudiant.getId());
        response.setNom(etudiant.getNom());
        response.setPrenom(etudiant.getPrenom());
        response.setDateNaissance(etudiant.getDateNaissance());
        response.setCin(etudiant.getCin());
        response.setEmail(etudiant.getEmail());
        response.setTelephone(etudiant.getTelephone());
        response.setCne(etudiant.getCne());
        response.setFiliereId(etudiant.getFiliere().getId());
        response.setFiliereCode(etudiant.getFiliere().getCode());
        response.setFiliereNom(etudiant.getFiliere().getNom());
        response.setBoursier(etudiant.isBoursier());
        response.setArchive(etudiant.isArchive());
        return response;
    }

    @ApplicationException(rollback = true)
    public static class EtudiantServiceException extends RuntimeException {
        private final ErrorType errorType;

        public EtudiantServiceException(ErrorType errorType, String message) {
            super(message);
            this.errorType = errorType;
        }

        public ErrorType getErrorType() {
            return errorType;
        }
    }

    public enum ErrorType {
        NOT_FOUND,
        CONFLICT,
        INVALID_FILIERE
    }
}
