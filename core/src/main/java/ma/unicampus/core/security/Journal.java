package ma.unicampus.core.security;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@Stateless
public class Journal {
    @PersistenceContext(unitName = "corePU") EntityManager em;
    @Inject HttpServletRequest requete;

    // La transaction indépendante conserve aussi les tentatives refusées.
    // WildFly refuse les méthodes sans annotation d'un EJB sécurisé.
    // Vue locale seulement, aucun endpoint REST d'écriture.
    @RolesAllowed({"ADMIN", "SCOLARITE", "ENSEIGNANT", "RESPONSABLE_FILIERE", "BIBLIOTHECAIRE",
            "COMPTABLE", "ETUDIANT", "SERVICE"})
    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void ajouter(String action, String cible, String resultat) {
        // Les requêtes techniques internes ne passent pas par la réécriture du Gateway.
        String ip = requete.isUserInRole("SERVICE") ? null : requete.getHeader("X-Real-IP");
        if (ip == null || !ip.matches("[0-9a-fA-F:.]{2,45}")) ip = requete.getRemoteAddr();
        String acteur = requete.getUserPrincipal() == null ? "anonyme" : requete.getUserPrincipal().getName();
        em.createNativeQuery("""
                insert into securite.audit (acteur, action, cible, resultat, ip)
                values (?1, ?2, ?3, ?4, ?5)
                """).setParameter(1, acteur).setParameter(2, action).setParameter(3, cible)
                .setParameter(4, resultat).setParameter(5, ip).executeUpdate();
    }

    public record Ligne(long id, String date, String acteur, String action, String cible, String resultat, String ip) {}

    public record Filtre(String acteur, String action, String resultat) {
        public Filtre {
            acteur = normaliser(acteur);
            action = normaliser(action);
            resultat = normaliser(resultat);
        }

        private static String normaliser(String valeur) {
            return valeur == null ? "" : valeur.strip();
        }
    }

    @RolesAllowed("ADMIN")
    @SuppressWarnings("unchecked")
    public List<Ligne> lire(long avant, int taille, Filtre filtre) {
        List<Object[]> lignes = em.createNativeQuery("""
                select id, cast(instant as text), acteur, action, cible, resultat, ip
                from securite.audit where id < ?1
                  and (?2 = '' or acteur = ?2)
                  and (?3 = '' or action = ?3)
                  and (?4 = '' or resultat = ?4)
                order by id desc
                """).setParameter(1, avant).setParameter(2, filtre.acteur())
                .setParameter(3, filtre.action()).setParameter(4, filtre.resultat())
                .setMaxResults(Math.clamp(taille, 1, 1000)).getResultList();
        return lignes.stream().map(r -> new Ligne(((Number) r[0]).longValue(), r[1].toString(),
                r[2].toString(), r[3].toString(), r[4].toString(), r[5].toString(), r[6].toString())).toList();
    }
}
