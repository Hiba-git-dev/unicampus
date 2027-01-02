package ma.unicampus.core.web.dashboard;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import ma.unicampus.core.security.Refus;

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
        if (identite.est("BIBLIOTHECAIRE") || identite.est("COMPTABLE")) {
            // Les indicateurs académiques ne font pas partie des domaines E3.
            return new Indicateurs(List.of(), List.of(), 0, 0);
        }
        if (identite.est("RESPONSABLE_FILIERE")) {
            Refus.exiger(identite.filiere() != null && (filtres.filiereId() == null
                    || identite.filiere().equals(filtres.filiereId())));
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
        var query = entityManager.createQuery("""
                SELECT n.module.code, COUNT(n), SUM(CASE WHEN n.valeur >= 10 THEN 1 ELSE 0 END)
                FROM Note n WHERE n.validee = true
                AND n.module.semestre.filiere.id = :filiereId
                AND (:tousSemestres = true OR n.module.semestre.id = :semestreId)
                AND (:tousSites = true OR n.module.semestre.filiere.etablissement.id = :etablissementId)
                GROUP BY n.module.code ORDER BY n.module.code
                """, Object[].class);
        query.setParameter("filiereId", f.filiereId());
        query.setParameter("tousSemestres", f.semestreId() == null);
        query.setParameter("semestreId", f.semestreId());
        query.setParameter("tousSites", f.etablissementId() == null);
        query.setParameter("etablissementId", f.etablissementId());
        return query.getResultList().stream().map(row -> {
            long total = ((Number) row[1]).longValue();
            long reussites = row[2] == null ? 0 : ((Number) row[2]).longValue();
            return new TauxModule((String) row[0], total, reussites, taux(reussites, total));
        }).toList();
    }

    private static void perimetreSeances(TypedQuery<?> query, Filtres f) {
        query.setParameter("toutesFilieres", f.filiereId() == null);
        query.setParameter("filiereId", f.filiereId());
        query.setParameter("sansDebut", f.debut() == null);
        query.setParameter("debut", f.debut() == null ? null : f.debut().atStartOfDay());
        query.setParameter("sansFin", f.fin() == null);
        query.setParameter("fin", f.fin() == null ? null : f.fin().plusDays(1).atStartOfDay());
    }

    private List<OccupationSalle> occupationSalles(Filtres f) {
        var query = entityManager.createQuery("""
                SELECT s.salle.code, COUNT(s) FROM Seance s
                WHERE (:toutesFilieres = true OR s.module.semestre.filiere.id = :filiereId)
                AND (:sansDebut = true OR s.dateDebut >= :debut)
                AND (:sansFin = true OR s.dateDebut < :fin)
                GROUP BY s.salle.code ORDER BY COUNT(s) DESC
                """, Object[].class);
        perimetreSeances(query, f);
        return query.getResultList().stream()
                .map(row -> new OccupationSalle((String) row[0], ((Number) row[1]).longValue()))
                .toList();
    }

    private long compterAbsences(Filtres f, Boolean justifiee) {
        var query = entityManager.createQuery("""
                SELECT COUNT(a) FROM Absence a
                WHERE (:toutesFilieres = true OR a.seance.module.semestre.filiere.id = :filiereId)
                AND (:toutesAbsences = true OR a.justifiee = :justifiee)
                AND (:sansDebut = true OR a.seance.dateDebut >= :debut)
                AND (:sansFin = true OR a.seance.dateDebut < :fin)
                """, Long.class);
        perimetreSeances(query, f);
        query.setParameter("toutesAbsences", justifiee == null);
        query.setParameter("justifiee", justifiee);
        return query.getSingleResult();
    }
}
