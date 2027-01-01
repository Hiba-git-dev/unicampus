package ma.unicampus.library.repository;

import ma.unicampus.library.api.dto.OuvrageEmprunte;
import ma.unicampus.library.domain.Pret;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;

public interface PretRepository extends JpaRepository<Pret, Long> {

    List<Pret> findByEtudiantIdAndRegulariseFalse(Long etudiantId);

    @EntityGraph(attributePaths = "exemplaire.ouvrage")
    List<Pret> findByEtudiantIdOrderByDateEmpruntDescIdDesc(Long etudiantId);

    @EntityGraph(attributePaths = "exemplaire.ouvrage")
    List<Pret> findByExemplaireOuvrageIdOrderByDateEmpruntDescIdDesc(Long ouvrageId);

    @EntityGraph(attributePaths = "exemplaire.ouvrage")
    List<Pret> findByDateRetourIsNullAndNiveauAlerteLessThanAndDateEcheanceBefore(int niveau, LocalDate date);

    @Query("""
            SELECT new ma.unicampus.library.api.dto.OuvrageEmprunte(o.id, o.titre, o.auteur, COUNT(p))
            FROM Pret p JOIN p.exemplaire e JOIN e.ouvrage o
            WHERE p.dateEmprunt BETWEEN :debut AND :fin
              AND (:etablissement = '' OR e.etablissementCode = :etablissement)
            GROUP BY o.id, o.titre, o.auteur
            ORDER BY COUNT(p) DESC, o.titre
            """)
    List<OuvrageEmprunte> plusEmpruntes(LocalDate debut, LocalDate fin, String etablissement, Pageable limite);
}
