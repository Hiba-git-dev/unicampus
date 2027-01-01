package ma.unicampus.notification.api;

import ma.unicampus.notification.domain.Notification;

import java.time.Instant;

/** Format convenu avec E2 : destinataire, type, titre, message, lien, date, lue. */
public record NotificationResponse(String id, String destinataire, String type, String titre, String message,
                                   String lien, Instant date, boolean lue) {

    public static NotificationResponse de(Notification n) {
        return new NotificationResponse(n.getId(), n.getDestinataire(), n.getType(), n.getTitre(), n.getMessage(),
                n.getLien(), n.getDate(), n.isLue());
    }
}
