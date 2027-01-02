package ma.unicampus.core.security;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.EJB;
import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import jakarta.interceptor.Interceptors;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.*;
import ma.unicampus.core.domain.*;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.service.MetierException;
import ma.unicampus.core.service.ReferentielCache;

import java.time.LocalDate;
import java.util.List;
import static ma.unicampus.core.service.MetierException.ErrorCode.*;
import static ma.unicampus.core.security.Refus.exiger;

@Stateless
@RolesAllowed("ADMIN")
@Interceptors(Audit.class)
public class Administration {
    @PersistenceContext(unitName = "corePU") EntityManager em;
    @Inject Identite utilisateur;
    @EJB ReferentielCache cache;
    @Inject java.time.Clock horloge;

    public record Structure(long id, String code, String nom, Long etablissementId) {}
    public record Donnees(@NotBlank @Size(max=32) String code, @NotBlank @Size(max=150) String nom,
                          @NotNull Long etablissementId) {}
    public record Delegation(@NotNull Long moduleId, @NotNull Long delegueId,
                             @NotNull LocalDate debut, @Min(1) @Max(30) int jours) {
        public LocalDate fin(java.time.Clock horloge) {
            if (debut == null || debut.isBefore(LocalDate.now(horloge)) || jours < 1 || jours > 30)
                throw new MetierException(BAD_REQUEST, "Délégation de 1 à 30 jours à partir d’aujourd’hui.");
            return debut.plusDays(jours - 1L);
        }
    }

    public List<Structure> etablissements() {
        return em.createQuery("select e from Etablissement e order by e.code", Etablissement.class)
                .getResultList().stream().map(e -> new Structure(e.getId(), e.getCode(), e.getNom(), null)).toList();
    }

    public Structure etablissement(Long id, String code, String nom) {
        var site = id == null ? new Etablissement(code, nom, null) : em.find(Etablissement.class, id);
        if (site == null) throw new MetierException(NOT_FOUND, "Établissement introuvable.");
        site.setCode(code);
        site.setNom(nom);
        if (id == null) em.persist(site);
        em.flush();
        return new Structure(site.getId(), site.getCode(), site.getNom(), null);
    }

    public List<Structure> filieres() {
        return em.createQuery("select f from Filiere f order by f.code", Filiere.class)
                .getResultList().stream().map(this::structure).toList();
    }

    private Structure structure(Filiere f) {
        return new Structure(f.getId(), f.getCode(), f.getNom(),
                f.getEtablissement() == null ? null : f.getEtablissement().getId());
    }

    public Structure enregistrerFiliere(Long id, Donnees d) {
        var e = em.find(Etablissement.class, d.etablissementId());
        if (e == null) throw new MetierException(NOT_FOUND, "Établissement introuvable.");
        var f = id == null ? new Filiere(d.code(), d.nom(), e) : em.find(Filiere.class, id);
        if (f == null) throw new MetierException(NOT_FOUND, "Filière introuvable.");
        f.setCode(d.code());
        f.setNom(d.nom());
        f.setEtablissement(e);
        if (id == null) em.persist(f);
        em.flush();
        cache.enregistrerFiliere(f.getId(), f.getCode());
        return structure(f);
    }

    @RolesAllowed("ENSEIGNANT")
    public Long deleguer(Delegation d) {
        LocalDate fin = d.fin(horloge);
        Module module = em.find(Module.class, d.moduleId(), LockModeType.PESSIMISTIC_WRITE);
        exiger(module != null && module.getResponsable() != null
                && module.getResponsable().getId().equals(utilisateur.enseignant()));
        if (d.delegueId().equals(utilisateur.enseignant()))
            throw new MetierException(BAD_REQUEST, "Choisir un autre enseignant.");
        Enseignant collegue = em.find(Enseignant.class, d.delegueId());
        if (collegue == null) throw new MetierException(NOT_FOUND, "Enseignant introuvable.");
        long conflits = em.createQuery("""
                select count(d) from DelegationNote d where d.module.id = :module
                and d.delegue.id = :prof and d.dateDebut <= :fin and d.dateFin >= :debut
                """, Long.class).setParameter("module", d.moduleId()).setParameter("prof", d.delegueId())
                .setParameter("debut", d.debut()).setParameter("fin", fin).getSingleResult();
        if (conflits > 0) throw new MetierException(CONFLICT, "Délégation déjà active sur cette période.");
        var delegation = new DelegationNote(module, module.getResponsable(), collegue, d.debut(), fin);
        em.persist(delegation);
        em.flush();
        return delegation.getId();
    }
}
