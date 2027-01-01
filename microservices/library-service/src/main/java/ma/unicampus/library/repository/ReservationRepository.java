package ma.unicampus.library.repository;

import ma.unicampus.library.domain.Reservation;
import ma.unicampus.library.domain.StatutReservation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    Optional<Reservation> findFirstByOuvrageIdAndStatutOrderByCreeLeAscIdAsc(Long ouvrageId, StatutReservation statut);

    Optional<Reservation> findByExemplaireIdAndStatut(Long exemplaireId, StatutReservation statut);

    boolean existsByOuvrageIdAndEtudiantIdAndStatutIn(Long ouvrageId, Long etudiantId,
                                                      Collection<StatutReservation> statuts);

    List<Reservation> findByStatutAndExpireLeBefore(StatutReservation statut, LocalDate date);

    @EntityGraph(attributePaths = "ouvrage")
    List<Reservation> findByEtudiantIdOrderByCreeLeDesc(Long etudiantId);
}
