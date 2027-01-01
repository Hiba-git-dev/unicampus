package ma.unicampus.tuition.repository;

import jakarta.persistence.LockModeType;
import ma.unicampus.tuition.domain.Facture;
import ma.unicampus.tuition.domain.StatutFacture;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FactureRepository extends JpaRepository<Facture, Long> {

    boolean existsByEtudiantIdAndAnnee(Long etudiantId, int annee);

    List<Facture> findByEtudiantIdOrderByAnneeDesc(Long etudiantId);

    Page<Facture> findByStatut(StatutFacture statut, Pageable pageable);

    @Query("SELECT f.id FROM Facture f WHERE f.statut = :statut ORDER BY f.id")
    List<Long> trouverIds(StatutFacture statut);

    /** Deux paiements simultanés sur la même facture passent l'un après l'autre. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Facture f WHERE f.id = :id")
    Optional<Facture> verrouiller(Long id);

    @Query("""
            SELECT DISTINCT f FROM Facture f JOIN f.echeances e
            WHERE e.date < :date AND f.statut IN (ma.unicampus.tuition.domain.StatutFacture.EMISE,
                                                  ma.unicampus.tuition.domain.StatutFacture.PARTIELLEMENT_PAYEE)
            ORDER BY f.id
            """)
    List<Facture> avecEcheanceDepassee(LocalDate date);

    String FILTRES = """
             f.statut <> ma.unicampus.tuition.domain.StatutFacture.EN_ATTENTE_MINISTERE
              AND (:annee = 0 OR f.annee = :annee)
              AND (:filiere = '' OR f.filiereCode = :filiere)
              AND (:etablissement = '' OR f.etablissementCode = :etablissement)
              AND f.dateCreation BETWEEN :debut AND :fin
            """;

    @Query("SELECT COALESCE(SUM(f.montantBrut - f.reduction), 0) FROM Facture f WHERE" + FILTRES)
    BigDecimal totalFacture(int annee, String filiere, String etablissement, LocalDate debut, LocalDate fin);

    @Query("SELECT COALESCE(SUM(p.montant), 0) FROM Paiement p JOIN p.facture f WHERE" + FILTRES)
    BigDecimal totalEncaisse(int annee, String filiere, String etablissement, LocalDate debut, LocalDate fin);
}
