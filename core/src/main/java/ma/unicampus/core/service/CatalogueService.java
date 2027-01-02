package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;

import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.api.dto.CatalogueDtos.EtablissementRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.EtablissementResponse;
import ma.unicampus.core.api.dto.CatalogueDtos.GroupeRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.GroupeResponse;
import ma.unicampus.core.api.dto.CatalogueDtos.ModuleRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.ModuleResponse;
import ma.unicampus.core.api.dto.CatalogueDtos.SalleRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SalleResponse;
import ma.unicampus.core.api.dto.CatalogueDtos.SemestreRequest;
import ma.unicampus.core.api.dto.CatalogueDtos.SemestreResponse;
import ma.unicampus.core.domain.Adresse;
import ma.unicampus.core.domain.Enseignant;
import ma.unicampus.core.domain.Etablissement;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Groupe;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.Salle;
import ma.unicampus.core.domain.Semestre;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Stateless
@RolesAllowed({"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE", "ENSEIGNANT", "ETUDIANT"})
public class CatalogueService {

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @EJB
    private ReferentielCache referentielCache;

    @RolesAllowed({"ADMIN"})
    public EtablissementResponse creerEtablissement(EtablissementRequest request) {
        Adresse adresse = new Adresse(request.rue(), request.ville(), request.codePostal(), request.pays());
        Etablissement etablissement = new Etablissement(request.code(), request.nom(), adresse);
        entityManager.persist(etablissement);
        entityManager.flush();
        return new EtablissementResponse(
                etablissement.getId(), etablissement.getCode(), etablissement.getNom(),
                adresse.getRue(), adresse.getVille(), adresse.getCodePostal(), adresse.getPays()
        );
    }

    @RolesAllowed({"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE"})
    @jakarta.interceptor.Interceptors(ma.unicampus.core.security.Audit.class)
    public SemestreResponse creerSemestre(SemestreRequest request) {
        if (!request.dateFin().isAfter(request.dateDebut())) {
            throw new MetierException(
                    MetierException.ErrorCode.BAD_REQUEST,
                    "La date de fin du semestre doit être postérieure à la date de début."
            );
        }
        Filiere filiere = entityManager.find(Filiere.class, request.filiereId());
        if (filiere == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "La filière demandée n’existe pas.");
        }
        Semestre semestre = new Semestre(
                request.code(),
                request.numero(),
                request.anneeUniversitaire(),
                request.dateDebut(),
                request.dateFin(),
                request.dateEcheanceInscription(),
                filiere
        );
        entityManager.persist(semestre);
        entityManager.flush();
        return versSemestreResponse(semestre);
    }

    public List<SemestreResponse> listerSemestresParFiliere(Long filiereId) {
        return entityManager.createNamedQuery(Semestre.FIND_BY_FILIERE, Semestre.class)
                .setParameter("filiereId", filiereId)
                .getResultList()
                .stream()
                .map(this::versSemestreResponse)
                .toList();
    }

    @RolesAllowed({"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE"})
    @jakarta.interceptor.Interceptors(ma.unicampus.core.security.Audit.class)
    public ModuleResponse creerModule(ModuleRequest request) {
        Semestre semestre = entityManager.find(Semestre.class, request.semestreId());
        if (semestre == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le semestre demandé n’existe pas.");
        }
        Enseignant responsable = null;
        if (request.responsableId() != null) {
            responsable = entityManager.find(Enseignant.class, request.responsableId());
            if (responsable == null) {
                throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’enseignant responsable n’existe pas.");
            }
        }
        double coef = request.coefficient() > 0 ? request.coefficient() : 1.0;
        Module module = new Module(
                request.code(),
                request.intitule(),
                request.creditsEcts(),
                coef,
                request.optionnel(),
                request.capaciteMax(),
                semestre,
                responsable
        );
        if (request.prerequisIds() != null) {
            for (Long prereqId : request.prerequisIds()) {
                Module prereq = entityManager.find(Module.class, prereqId);
                if (prereq == null) {
                    throw new MetierException(
                            MetierException.ErrorCode.BAD_REQUEST,
                            "Le module prérequis " + prereqId + " n’existe pas."
                    );
                }
                module.getPrerequis().add(prereq);
            }
        }
        entityManager.persist(module);
        entityManager.flush();
        return versModuleResponse(module);
    }

    public List<ModuleResponse> listerModulesParSemestre(Long semestreId) {
        return entityManager.createNamedQuery(Module.FIND_BY_SEMESTRE, Module.class)
                .setParameter("semestreId", semestreId)
                .getResultList()
                .stream()
                .map(this::versModuleResponse)
                .toList();
    }

    @RolesAllowed({"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE"})
    @jakarta.interceptor.Interceptors(ma.unicampus.core.security.Audit.class)
    public GroupeResponse creerGroupe(GroupeRequest request) {
        Semestre semestre = entityManager.find(Semestre.class, request.semestreId());
        if (semestre == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "Le semestre demandé n’existe pas.");
        }
        Groupe groupe = new Groupe(request.code(), request.libelle(), request.capacite(), semestre);
        entityManager.persist(groupe);
        entityManager.flush();
        return new GroupeResponse(groupe.getId(), groupe.getCode(), groupe.getLibelle(),
                groupe.getCapacite(), semestre.getId());
    }

    @RolesAllowed({"ADMIN", "RESPONSABLE_FILIERE", "SCOLARITE"})
    public SalleResponse creerSalle(SalleRequest request) {
        Etablissement etablissement = entityManager.find(Etablissement.class, request.etablissementId());
        if (etablissement == null) {
            throw new MetierException(MetierException.ErrorCode.NOT_FOUND, "L’établissement demandé n’existe pas.");
        }
        Salle salle = new Salle(request.code(), request.nom(), request.capacite(), request.type(), etablissement);
        entityManager.persist(salle);
        entityManager.flush();
        if (referentielCache != null) {
            referentielCache.enregistrerSalle(salle.getId(), salle.getCode());
        }
        return new SalleResponse(salle.getId(), salle.getCode(), salle.getNom(),
                salle.getCapacite(), salle.getType(), etablissement.getId());
    }

    public List<SalleResponse> listerSalles() {
        return entityManager.createNamedQuery(Salle.FIND_ALL, Salle.class)
                .getResultList()
                .stream()
                .map(s -> new SalleResponse(s.getId(), s.getCode(), s.getNom(),
                        s.getCapacite(), s.getType(), s.getEtablissement().getId()))
                .toList();
    }

    private SemestreResponse versSemestreResponse(Semestre s) {
        return new SemestreResponse(
                s.getId(), s.getCode(), s.getNumero(), s.getAnneeUniversitaire(),
                s.getDateDebut(), s.getDateFin(), s.getDateEcheanceInscription(),
                s.getFiliere().getId()
        );
    }

    private ModuleResponse versModuleResponse(Module m) {
        Set<Long> prerequisIds = m.getPrerequis().stream()
                .map(Module::getId)
                .collect(Collectors.toSet());
        return new ModuleResponse(
                m.getId(), m.getCode(), m.getIntitule(), m.getCreditsEcts(), m.getCoefficient(),
                m.isOptionnel(), m.getCapaciteMax(), m.getPlacesOccupees(),
                m.getSemestre().getId(),
                m.getResponsable() != null ? m.getResponsable().getId() : null,
                prerequisIds,
                m.getVersion()
        );
    }
}
