package ma.unicampus.notification.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    List<Notification> findTop50ByStatutAndProchainEssaiLessThanEqualOrderByDateAsc(StatutEnvoi statut, Instant date);

    Page<Notification> findByDestinataireOrderByDateDesc(String destinataire, Pageable pageable);

    Page<Notification> findByDestinataireAndLueOrderByDateDesc(String destinataire, boolean lue, Pageable pageable);

    Optional<Notification> findByIdAndDestinataire(String id, String destinataire);

    long countByDestinataireAndLueFalse(String destinataire);
}
