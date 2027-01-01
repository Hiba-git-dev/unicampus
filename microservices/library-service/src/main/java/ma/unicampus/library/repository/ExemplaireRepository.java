package ma.unicampus.library.repository;

import ma.unicampus.library.domain.Exemplaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExemplaireRepository extends JpaRepository<Exemplaire, Long> {

    boolean existsByCodeBarres(String codeBarres);

    List<Exemplaire> findByOuvrageIdOrderByEtablissementCodeAscRayonAsc(Long ouvrageId);
}
