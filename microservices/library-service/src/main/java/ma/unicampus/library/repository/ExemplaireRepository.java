package ma.unicampus.library.repository;

import ma.unicampus.library.domain.Exemplaire;
import ma.unicampus.library.domain.StatutExemplaire;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ExemplaireRepository extends JpaRepository<Exemplaire, Long> {

    boolean existsByCodeBarres(String codeBarres);

    boolean existsByOuvrageIdAndStatut(Long ouvrageId, StatutExemplaire statut);

    @Query("SELECT e.ouvrage.id FROM Exemplaire e WHERE e.id = :id")
    Optional<Long> trouverOuvrageId(Long id);

    List<Exemplaire> findByOuvrageIdOrderByEtablissementCodeAscRayonAsc(Long ouvrageId);
}
