package ma.unicampus.core.service;

import jakarta.annotation.security.RolesAllowed;
import jakarta.interceptor.Interceptors;
import ma.unicampus.core.security.Audit;

import jakarta.ejb.ApplicationException;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import ma.unicampus.core.api.dto.EtudiantRequest;
import ma.unicampus.core.api.dto.EtudiantResponse;
import ma.unicampus.core.api.dto.EtudiantSearchCriteria;
import ma.unicampus.core.api.dto.PageResponse;
import ma.unicampus.core.domain.DossierAcademique;
import ma.unicampus.core.domain.Etudiant;
import ma.unicampus.core.domain.Filiere;
import ma.unicampus.core.domain.Personne;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Stateless
@RolesAllowed({"SCOLARITE"})
@Interceptors(Audit.class)
public class EtudiantService {

    @jakarta.inject.Inject
    private ma.unicampus.core.security.Identite identite;
    @jakarta.inject.Inject private java.time.Clock horloge;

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

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ETUDIANT", "ENSEIGNANT", "SERVICE"})
    public EtudiantResponse trouverParId(Long id) {
        return versResponse(trouverEtudiant(id));
    }

    @RolesAllowed({"SCOLARITE", "RESPONSABLE_FILIERE", "ENSEIGNANT"})
    public PageResponse<EtudiantResponse> rechercher(EtudiantSearchCriteria criteria) {
        EtudiantSearchCriteria effectifs = criteria != null ? criteria : new EtudiantSearchCriteria();
        int page = Math.max(0, effectifs.getPage());
        int size = effectifs.getSize() <= 0
                ? EtudiantSearchCriteria.DEFAULT_SIZE
                : Math.min(effectifs.getSize(), EtudiantSearchCriteria.MAX_SIZE);

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<Etudiant> query = cb.createQuery(Etudiant.class);
        Root<Etudiant> root = query.from(Etudiant.class);
        List<Predicate> predicats = construirePredicats(cb, query, root, effectifs);
        if (!predicats.isEmpty()) {
            query.where(predicats.toArray(new Predicate[0]));
        }
        query.orderBy(cb.asc(root.get("nom")), cb.asc(root.get("prenom")));

        TypedQuery<Etudiant> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult(page * size);
        typedQuery.setMaxResults(size);
        List<EtudiantResponse> items = typedQuery.getResultList()
                .stream()
                .map(this::versResponse)
                .toList();

        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Etudiant> countRoot = countQuery.from(Etudiant.class);
        List<Predicate> countPredicats = construirePredicats(cb, countQuery, countRoot, effectifs);
        countQuery.select(cb.count(countRoot));
        if (!countPredicats.isEmpty()) {
            countQuery.where(countPredicats.toArray(new Predicate[0]));
        }
        long total = entityManager.createQuery(countQuery).getSingleResult();

        return new PageResponse<>(items, page, size, total);
    }

    private List<Predicate> construirePredicats(CriteriaBuilder cb,
                                                CriteriaQuery<?> query,
                                                Root<Etudiant> root,
                                                EtudiantSearchCriteria criteria) {
        List<Predicate> predicats = new ArrayList<>();
        if (identite != null && identite.est("RESPONSABLE_FILIERE")) {
            predicats.add(cb.equal(root.get("filiere").get("id"), identite.filiere()));
        }
        if (identite != null && identite.est("ENSEIGNANT")) {
            var inscriptions = query.subquery(Long.class);
            var i = inscriptions.from(ma.unicampus.core.domain.InscriptionPedagogique.class);
            var delegations = inscriptions.subquery(Long.class);
            var d = delegations.from(ma.unicampus.core.domain.DelegationNote.class);
            var responsable = i.get("module").get("responsable");
            delegations.select(d.get("id")).where(cb.equal(d.get("module"), i.get("module")),
                    cb.equal(d.get("delegant"), responsable),
                    cb.equal(d.get("delegue").get("id"), identite.enseignant()),
                    cb.between(cb.literal(java.time.LocalDate.now(horloge)), d.get("dateDebut"), d.get("dateFin")));
            inscriptions.select(i.get("id")).where(cb.equal(i.get("etudiant"), root),
                    cb.equal(i.get("statut"), ma.unicampus.core.domain.StatutInscription.VALIDEE),
                    cb.or(cb.equal(responsable.get("id"), identite.enseignant()), cb.exists(delegations)));
            predicats.add(cb.exists(inscriptions));
        }

        if (criteria.getNom() != null && !criteria.getNom().isBlank()) {
            String motif = "%" + criteria.getNom().trim().toLowerCase(Locale.ROOT) + "%";
            Predicate matchNom = cb.like(cb.lower(root.get("nom")), motif);
            Predicate matchPrenom = cb.like(cb.lower(root.get("prenom")), motif);
            predicats.add(cb.or(matchNom, matchPrenom));
        }

        if (criteria.getCne() != null && !criteria.getCne().isBlank()) {
            String motifCne = "%" + criteria.getCne().trim().toLowerCase(Locale.ROOT) + "%";
            predicats.add(cb.like(cb.lower(root.get("cne")), motifCne));
        }

        if (criteria.getFiliereId() != null) {
            predicats.add(cb.equal(root.get("filiere").get("id"), criteria.getFiliereId()));
        }

        if (criteria.getPromotion() != null && !criteria.getPromotion().isBlank()) {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<DossierAcademique> dossierRoot = subquery.from(DossierAcademique.class);
            subquery.select(dossierRoot.get("etudiant").get("id"))
                    .where(
                            cb.equal(dossierRoot.get("etudiant").get("id"), root.get("id")),
                            cb.equal(dossierRoot.get("promotion"), criteria.getPromotion().trim())
                    );
            predicats.add(cb.exists(subquery));
        }

        if (criteria.getStatut() != null) {
            switch (criteria.getStatut()) {
                case ACTIF -> predicats.add(cb.isFalse(root.get("archive")));
                case ARCHIVE -> predicats.add(cb.isTrue(root.get("archive")));
                case BOURSIER -> predicats.add(cb.isTrue(root.get("boursier")));
                case NON_BOURSIER -> predicats.add(cb.isFalse(root.get("boursier")));
            }
        }

        return predicats;
    }

    public EtudiantResponse archiver(Long id) {
        Etudiant etudiant = trouverEtudiant(id);
        etudiant.setArchive(true);
        entityManager.flush();
        return versResponse(etudiant);
    }

    private void verifierUnicite(EtudiantRequest request, Long etudiantId) {
        if (existePersonneParCin(request.getCin(), etudiantId)) {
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
        if (existePersonneParEmail(request.getEmail(), etudiantId)) {
            throw new EtudiantServiceException(
                    ErrorType.CONFLICT,
                    "L’adresse email est déjà utilisée par une autre personne."
            );
        }
    }

    private boolean existePersonneParCin(String cin, Long etudiantId) {
        if (etudiantId == null) {
            return entityManager.createNamedQuery(Personne.COUNT_BY_CIN, Long.class)
                    .setParameter("cin", cin)
                    .getSingleResult() > 0;
        }
        return entityManager.createNamedQuery(Personne.COUNT_BY_CIN_EXCLUDING_ID, Long.class)
                .setParameter("cin", cin)
                .setParameter("id", etudiantId)
                .getSingleResult() > 0;
    }

    private boolean existePersonneParEmail(String email, Long etudiantId) {
        if (etudiantId == null) {
            return entityManager.createNamedQuery(Personne.COUNT_BY_EMAIL, Long.class)
                    .setParameter("email", email)
                    .getSingleResult() > 0;
        }
        return entityManager.createNamedQuery(Personne.COUNT_BY_EMAIL_EXCLUDING_ID, Long.class)
                .setParameter("email", email)
                .setParameter("id", etudiantId)
                .getSingleResult() > 0;
    }

    private boolean existeEtudiantAvecCne(String cne, Long etudiantId) {
        if (etudiantId == null) {
            return entityManager.createNamedQuery(Etudiant.COUNT_BY_CNE, Long.class)
                    .setParameter("cne", cne)
                    .getSingleResult() > 0;
        }
        return entityManager.createNamedQuery(Etudiant.COUNT_BY_CNE_EXCLUDING_ID, Long.class)
                .setParameter("cne", cne)
                .setParameter("id", etudiantId)
                .getSingleResult() > 0;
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
        if (identite != null && (identite.est("ENSEIGNANT") || identite.est("SERVICE"))) {
            response.setEmail(etudiant.getEmail());
            if (identite.est("SERVICE")) {
                response.setNom(null);
                response.setPrenom(null);
                response.setTelephone(etudiant.getTelephone());
            }
            return response;
        }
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
        response.setVersion(etudiant.getVersion());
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
