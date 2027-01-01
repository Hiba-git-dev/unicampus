package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.DiplomeAnterieurRequest;
import ma.unicampus.core.api.dto.DiplomeAnterieurResponse;
import ma.unicampus.core.api.dto.DossierAcademiqueRequest;
import ma.unicampus.core.api.dto.DossierAcademiqueResponse;
import ma.unicampus.core.api.dto.PieceJustificativeResponse;
import ma.unicampus.core.api.dto.SanctionRequest;
import ma.unicampus.core.api.dto.SanctionResponse;
import ma.unicampus.core.domain.DiplomeAnterieur;
import ma.unicampus.core.domain.DossierAcademique;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.PieceJustificative;
import ma.unicampus.core.domain.Sanction;

import java.util.List;

@Stateless
@RolesAllowed({"SCOLARITE"})
@Interceptors(Audit.class)
public class DossierAcademiqueService {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    public DossierAcademiqueResponse creerOuMettreAJour(Long etudiantId, DossierAcademiqueRequest request) {
        Etudiant etudiant = trouverEtudiantActif(etudiantId);
        DossierAcademique dossier = chercherDossier(etudiantId);
        if (dossier == null) {
            dossier = new DossierAcademique(
                    etudiant,
                    request.getParcours(),
                    request.getPromotion(),
                    request.getCreditsEctsValides()
            );
            entityManager.persist(dossier);
        } else {
            dossier.setParcours(request.getParcours());
            dossier.setPromotion(request.getPromotion());
            dossier.setCreditsEctsValides(request.getCreditsEctsValides());
        }
        entityManager.flush();
        return versResponse(dossier);
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
    public DossierAcademiqueResponse trouverParEtudiantId(Long etudiantId) {
        return versResponse(exigerDossier(etudiantId));
    }

    public DiplomeAnterieurResponse ajouterDiplome(Long etudiantId, DiplomeAnterieurRequest request) {
        DossierAcademique dossier = exigerDossierEtudiantActif(etudiantId);
        DiplomeAnterieur diplome = new DiplomeAnterieur(
                dossier,
                request.getIntitule(),
                request.getEtablissementOrigine(),
                request.getAnneeObtention(),
                request.getMention()
        );
        entityManager.persist(diplome);
        dossier.getDiplomes().add(diplome);
        entityManager.flush();
        return versDiplomeResponse(diplome);
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
    public List<DiplomeAnterieurResponse> listerDiplomes(Long etudiantId) {
        DossierAcademique dossier = exigerDossier(etudiantId);
        return entityManager.createNamedQuery(DiplomeAnterieur.FIND_BY_DOSSIER_ID, DiplomeAnterieur.class)
                .setParameter("dossierId", dossier.getId())
                .getResultList()
                .stream()
                .map(this::versDiplomeResponse)
                .toList();
    }

    public void supprimerDiplome(Long etudiantId, Long diplomeId) {
        DossierAcademique dossier = exigerDossierEtudiantActif(etudiantId);
        DiplomeAnterieur diplome = entityManager.find(DiplomeAnterieur.class, diplomeId);
        if (diplome == null || !diplome.getDossier().getId().equals(dossier.getId())) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le diplôme demandé n’existe pas.");
        }
        dossier.getDiplomes().remove(diplome);
        entityManager.remove(diplome);
        entityManager.flush();
    }

    public SanctionResponse ajouterSanction(Long etudiantId, SanctionRequest request) {
        if (request.getDateFin() != null && request.getDateFin().isBefore(request.getDateSanction())) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "La date de fin de la sanction ne peut pas précéder la date de sanction."
            );
        }
        DossierAcademique dossier = exigerDossierEtudiantActif(etudiantId);
        Sanction sanction = new Sanction(
                dossier,
                request.getType(),
                request.getMotif(),
                request.getDateSanction(),
                request.getDateFin()
        );
        entityManager.persist(sanction);
        dossier.getSanctions().add(sanction);
        entityManager.flush();
        return versSanctionResponse(sanction);
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT"})
    public List<SanctionResponse> listerSanctions(Long etudiantId) {
        DossierAcademique dossier = exigerDossier(etudiantId);
        return entityManager.createNamedQuery(Sanction.FIND_BY_DOSSIER_ID, Sanction.class)
                .setParameter("dossierId", dossier.getId())
                .getResultList()
                .stream()
                .map(this::versSanctionResponse)
                .toList();
    }

    public SanctionResponse desactiverSanction(Long etudiantId, Long sanctionId) {
        DossierAcademique dossier = exigerDossierEtudiantActif(etudiantId);
        Sanction sanction = entityManager.find(Sanction.class, sanctionId);
        if (sanction == null || !sanction.getDossier().getId().equals(dossier.getId())) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "La sanction demandée n’existe pas.");
        }
        sanction.setActive(false);
        entityManager.flush();
        return versSanctionResponse(sanction);
    }

    DossierAcademique exigerDossier(Long etudiantId) {
        DossierAcademique dossier = chercherDossier(etudiantId);
        if (dossier == null) {
            throw new MetierException(
                    MetierException.ErrorCode.NOT_FOUND,
                    "Le dossier académique de cet étudiant n’existe pas."
            );
        }
        return dossier;
    }

    private DossierAcademique exigerDossierEtudiantActif(Long etudiantId) {
        trouverEtudiantActif(etudiantId);
        return exigerDossier(etudiantId);
    }

    private DossierAcademique chercherDossier(Long etudiantId) {
        List<DossierAcademique> resultats = entityManager
                .createNamedQuery(DossierAcademique.FIND_BY_ETUDIANT_ID, DossierAcademique.class)
                .setParameter("etudiantId", etudiantId)
                .getResultList();
        return resultats.isEmpty() ? null : resultats.get(0);
    }

    private Etudiant trouverEtudiantActif(Long etudiantId) {
        Etudiant etudiant = entityManager.find(Etudiant.class, etudiantId);
        if (etudiant == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’étudiant demandé n’existe pas.");
        }
        if (etudiant.isArchive()) {
            throw new MetierException(
                    MetierException.ErrorCode.CONFLICT,
                    "Le dossier d’un étudiant archivé ne peut pas être modifié."
            );
        }
        return etudiant;
    }

    private DossierAcademiqueResponse versResponse(DossierAcademique dossier) {
        DossierAcademiqueResponse response = new DossierAcademiqueResponse();
        response.setId(dossier.getId());
        response.setEtudiantId(dossier.getEtudiant().getId());
        response.setParcours(dossier.getParcours());
        response.setPromotion(dossier.getPromotion());
        response.setCreditsEctsValides(dossier.getCreditsEctsValides());
        response.setVersion(dossier.getVersion());
        response.setDiplomes(dossier.getDiplomes().stream().map(this::versDiplomeResponse).toList());
        response.setSanctions(dossier.getSanctions().stream().map(this::versSanctionResponse).toList());
        response.setPieces(dossier.getPieces().stream().map(PieceJustificativeService::versResponse).toList());
        return response;
    }

    private DiplomeAnterieurResponse versDiplomeResponse(DiplomeAnterieur diplome) {
        DiplomeAnterieurResponse response = new DiplomeAnterieurResponse();
        response.setId(diplome.getId());
        response.setIntitule(diplome.getIntitule());
        response.setEtablissementOrigine(diplome.getEtablissementOrigine());
        response.setAnneeObtention(diplome.getAnneeObtention());
        response.setMention(diplome.getMention());
        return response;
    }

    private SanctionResponse versSanctionResponse(Sanction sanction) {
        SanctionResponse response = new SanctionResponse();
        response.setId(sanction.getId());
        response.setType(sanction.getType());
        response.setMotif(sanction.getMotif());
        response.setDateSanction(sanction.getDateSanction());
        response.setDateFin(sanction.getDateFin());
        response.setActive(sanction.isActive());
        return response;
    }
}
