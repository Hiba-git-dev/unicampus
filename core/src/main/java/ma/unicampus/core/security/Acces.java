package ma.unicampus.core.security;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import ma.unicampus.core.domain.DelegationNote;
import ma.unicampus.core.domain.Module;
import ma.unicampus.core.domain.StatutInscription;
import java.time.LocalDate;
import static ma.unicampus.core.security.Refus.exiger;

/** Contrôles de propriété communs aux Servlets et aux ressources JAX-RS. */
@RequestScoped
public class Acces {
    @Inject Identite utilisateur;
    @Inject java.time.Clock horloge;
    @PersistenceContext(unitName = "corePU") EntityManager em;

    public void etudiant(Long id) {
        if (utilisateur.est("ETUDIANT")) {
            exiger(id != null && id.equals(utilisateur.etudiant()));
        } else if (utilisateur.est("ENSEIGNANT")) {
            exiger(utilisateur.enseignant() != null && em.createQuery("""
                    select count(i) from InscriptionPedagogique i where i.etudiant.id = :id
                    and i.statut = :statut and (i.module.responsable.id = :prof or exists
                    (select d.id from DelegationNote d where d.module = i.module and d.delegue.id = :prof
                    and d.delegant = i.module.responsable and :jour between d.dateDebut and d.dateFin))
                    """, Long.class).setParameter("id", id).setParameter("prof", utilisateur.enseignant())
                    .setParameter("jour", LocalDate.now(horloge)).setParameter("statut", StatutInscription.VALIDEE)
                    .getSingleResult() > 0);
        } else if (utilisateur.est("RESPONSABLE_FILIERE")) {
            exiger(utilisateur.filiere() != null && em.createQuery("""
                    select count(e) from Etudiant e where e.id = :id and e.filiere.id = :f
                    """, Long.class).setParameter("id", id).setParameter("f", utilisateur.filiere())
                    .getSingleResult() == 1);
        }
    }

    public void filiere(Long id) {
        if (utilisateur.est("RESPONSABLE_FILIERE")) exiger(id != null && id.equals(utilisateur.filiere()));
    }

    public void semestre(Long id) {
        if (!utilisateur.est("RESPONSABLE_FILIERE")) return;
        var semestre = em.find(ma.unicampus.core.domain.Semestre.class, id);
        exiger(semestre != null);
        filiere(semestre.getFiliere().getId());
    }

    public void moduleDeFiliere(Long id) {
        if (utilisateur.est("RESPONSABLE_FILIERE")) exiger(module(id));
    }

    public boolean module(Long id) {
        Module m = em.find(Module.class, id);
        if (m == null) return false;
        if (utilisateur.est("RESPONSABLE_FILIERE")) {
            return m.getSemestre().getFiliere().getId().equals(utilisateur.filiere());
        }
        Long prof = utilisateur.enseignant();
        if (prof == null || m.getResponsable() == null) return false;
        return m.getResponsable().getId().equals(prof)
                || em.createNamedQuery(DelegationNote.COUNT_ACTIVE, Long.class)
                    .setParameter("moduleId", id).setParameter("delegueId", prof)
                    .setParameter("dateJour", LocalDate.now(horloge)).getSingleResult() > 0;
    }

    public void saisie(Long etudiantId, Long moduleId) {
        exiger(module(moduleId));
        exiger(em.createQuery("""
                select count(i) from InscriptionPedagogique i where i.etudiant.id = :e
                and i.module.id = :m and i.statut = :s
                """, Long.class).setParameter("e", etudiantId).setParameter("m", moduleId)
                .setParameter("s", StatutInscription.VALIDEE).getSingleResult() > 0);
    }
}
