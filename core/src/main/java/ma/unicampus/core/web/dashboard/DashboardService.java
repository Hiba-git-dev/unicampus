package ma.unicampus.core.web.dashboard;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDate;
import java.util.List;

/**
 * Indicateurs dashboard F-30/F-31 depuis les données E1.
 * Recouvrement et livres empruntés dépendent des microservices E3
 * et restent à brancher quand leurs contrats seront disponibles.
 */
@Stateless
public class DashboardService {

    public record Filtres(Long etablissementId, Long filiereId, Long semestreId,
                          LocalDate debut, LocalDate fin) {
    }

    public record TauxModule(String moduleCode, long total, long reussites, double taux) {
    }

    public record OccupationSalle(String salleCode, long seances) {
    }

    public record Indicateurs(List<TauxModule> tauxParModule, List<OccupationSalle> occupationSalles,
                              long absences, long absencesJustifiees) {
    }

    @jakarta.inject.Inject
    private ma.unicampus.core.security.Identite identite;

    @PersistenceContext(unitName = "corePU")
    private EntityManager entityManager;

    @jakarta.annotation.security.RolesAllowed({"ADMIN", "SCOLARITE", "RESPONSABLE_FILIERE", "BIBLIOTHECAIRE", "COMPTABLE"})
    @jakarta.interceptor.Interceptors(ma.unicampus.core.security.Audit.class)
    public Indicateurs indicateurs(Filtres filtres) {
        if (identite.est("RESPONSABLE_FILIERE")) {
            filtres = new Filtres(filtres.etablissementId(), identite.filiere(), filtres.semestreId(),
                    filtres.debut(), filtres.fin());
        }
        return new Indicateurs(identite.est("RESPONSABLE_FILIERE") ? tauxParModule(filtres) : List.of(), occupationSalles(filtres),
                compterAbsences(filtres, null), compterAbsences(filtres, true));
    }

    static double taux(long reussites, long total) {
        return total == 0 ? 0.0 : Math.round(reussites * 1000.0 / total) / 10.0;
    }

    private List<TauxModule> tauxParModule(Filtres f) {
        String jpql = "SELECT n.module.code, COUNT(n), SUM(CASE WHEN n.valeur >= 10 THEN 1 ELSE 0 END) "
                + "FROM Note n WHERE n.validee = true"
                + (f.semestreId() != null ? " AND n.module.semestre.id = :semestreId" : "")
                + (f.filiereId() != null ? " AND n.module.semestre.filiere.id = :filiereId" : "")
                + (f.etablissementId() != null ? " AND n.module.semestre.filiere.etablissement.id = :etablissementId" : "")
                + " GROUP BY n.module.code ORDER BY n.module.code";
        var query = entityManager.createQuery(jpql, Object[].class);
        if (f.semestreId() != null) query.setParameter("semestreId", f.semestreId());
        if (f.filiereId() != null) query.setParameter("filiereId", f.filiereId());
        if (f.etablissementId() != null) query.setParameter("etablissementId", f.etablissementId());
        return query.getResultList().stream().map(row -> {
            long total = ((Number) row[1]).longValue();
            long reussites = row[2] == null ? 0 : ((Number) row[2]).longValue();
            return new TauxModule((String) row[0], total, reussites, taux(reussites, total));
        }).toList();
    }

    private List<OccupationSalle> occupationSalles(Filtres f) {
        String jpql = "SELECT s.salle.code, COUNT(s) FROM Seance s WHERE 1=1"
                + (f.debut() != null ? " AND s.dateDebut >= :debut" : "")
                + (f.fin() != null ? " AND s.dateDebut < :fin" : "")
                + " GROUP BY s.salle.code ORDER BY COUNT(s) DESC";
        var query = entityManager.createQuery(jpql, Object[].class);
        if (f.debut() != null) query.setParameter("debut", f.debut().atStartOfDay());
        if (f.fin() != null) query.setParameter("fin", f.fin().plusDays(1).atStartOfDay());
        return query.getResultList().stream()
                .map(row -> new OccupationSalle((String) row[0], ((Number) row[1]).longValue()))
                .toList();
    }

    private long compterAbsences(Filtres f, Boolean justifiee) {
        String jpql = "SELECT COUNT(a) FROM Absence a WHERE 1=1"
                + (justifiee != null ? " AND a.justifiee = :justifiee" : "")
                + (f.debut() != null ? " AND a.seance.dateDebut >= :debut" : "")
                + (f.fin() != null ? " AND a.seance.dateDebut < :fin" : "");
        var query = entityManager.createQuery(jpql, Long.class);
        if (justifiee != null) query.setParameter("justifiee", justifiee);
        if (f.debut() != null) query.setParameter("debut", f.debut().atStartOfDay());
        if (f.fin() != null) query.setParameter("fin", f.fin().plusDays(1).atStartOfDay());
        return query.getSingleResult();
    }
}
