package ma.unicampus.internship.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConventionRepository extends JpaRepository<Convention, Long> {

    boolean existsByReference(String reference);

    List<Convention> findByEtudiantIdOrderByIdDesc(Long etudiantId);

    List<Convention> findByEncadrantEmailIgnoreCaseOrderByIdDesc(String encadrantEmail);

    Page<Convention> findByStatut(StatutConvention statut, Pageable pageable);
}
