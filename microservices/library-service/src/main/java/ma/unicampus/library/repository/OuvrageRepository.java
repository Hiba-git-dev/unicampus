package ma.unicampus.library.repository;

import ma.unicampus.library.domain.Ouvrage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OuvrageRepository extends JpaRepository<Ouvrage, Long> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, Long id);

    /** Un critère vide ("") est ignoré. Requête paramétrée uniquement (S-11). */
    @Query("""
            SELECT o FROM Ouvrage o
            WHERE LOCATE(LOWER(:titre), LOWER(o.titre)) > 0
              AND LOCATE(LOWER(:auteur), LOWER(o.auteur)) > 0
              AND (:etablissement = '' OR EXISTS (
                    SELECT e.id FROM Exemplaire e
                    WHERE e.ouvrage = o AND e.etablissementCode = :etablissement))
            """)
    Page<Ouvrage> rechercher(String titre, String auteur, String etablissement, Pageable pageable);
}
