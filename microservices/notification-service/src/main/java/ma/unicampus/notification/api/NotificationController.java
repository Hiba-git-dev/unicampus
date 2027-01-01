package ma.unicampus.notification.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import ma.unicampus.commun.PageResponse;
import ma.unicampus.commun.erreurs.IntrouvableException;
import ma.unicampus.commun.securite.Utilisateur;
import ma.unicampus.notification.domain.Notification;
import ma.unicampus.notification.domain.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** F-27. Le destinataire vient toujours du jeton, jamais de la requête (S-07). */
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Historique de l'utilisateur connecté (F-27)")
public class NotificationController {

    private final NotificationRepository notifications;

    public NotificationController(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    @Operation(summary = "Mes notifications, les plus récentes d'abord")
    public PageResponse<NotificationResponse> lister(
            @RequestParam(required = false) Boolean lue,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            JwtAuthenticationToken jeton) {
        PageRequest pagination = PageRequest.of(page, size);
        String moi = destinataire(jeton);
        return PageResponse.de((lue == null
                ? notifications.findByDestinataireOrderByDateDesc(moi, pagination)
                : notifications.findByDestinataireAndLueOrderByDateDesc(moi, lue, pagination))
                .map(NotificationResponse::de));
    }

    @GetMapping("/non-lues")
    @Operation(summary = "Nombre de notifications non lues")
    public Map<String, Long> nonLues(JwtAuthenticationToken jeton) {
        return Map.of("nombre", notifications.countByDestinataireAndLueFalse(destinataire(jeton)));
    }

    @PutMapping("/{id}/lue")
    @Operation(summary = "Marquer une de mes notifications comme lue")
    public NotificationResponse marquerLue(@PathVariable String id, JwtAuthenticationToken jeton) {
        Notification n = notifications.findByIdAndDestinataire(id, destinataire(jeton))
                .orElseThrow(() -> new IntrouvableException("La notification demandée n'existe pas."));
        n.marquerLue();
        return NotificationResponse.de(notifications.save(n));
    }

    private static String destinataire(JwtAuthenticationToken jeton) {
        Utilisateur utilisateur = Utilisateur.de(jeton);
        if (utilisateur.email() == null) {
            throw utilisateur.refuser("notifications (jeton sans email)");
        }
        return utilisateur.email();
    }
}
