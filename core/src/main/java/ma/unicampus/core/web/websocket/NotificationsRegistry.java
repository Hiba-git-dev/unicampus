package ma.unicampus.core.web.websocket;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Notifications par utilisateur, en mémoire.
 * Le service E3 publiera ici via NotificationPublisher ; la persistance
 * et l'historique F-25/F-27 restent côté notification-service.
 */
public class NotificationsRegistry {

    public record Notification(long id, String destinataire, String type, String titre,
                               String message, String lien, Instant date, boolean lue) {
        Notification marquerLue() {
            return new Notification(id, destinataire, type, titre, message, lien, date, true);
        }
    }

    private static final int MAX_PAR_UTILISATEUR = 50;

    private final AtomicLong sequence = new AtomicLong();
    private final Map<String, Deque<Notification>> parUtilisateur = new ConcurrentHashMap<>();

    public Notification publier(String destinataire, String type, String titre, String message, String lien) {
        if (destinataire == null || destinataire.isBlank() || titre == null || titre.isBlank()) {
            throw new IllegalArgumentException("Destinataire et titre obligatoires.");
        }
        Notification notification = new Notification(sequence.incrementAndGet(), destinataire,
                type == null ? "INFO" : type, titre, message == null ? "" : message,
                lien, Instant.now(), false);
        Deque<Notification> liste = parUtilisateur.computeIfAbsent(destinataire, u -> new ArrayDeque<>());
        synchronized (liste) {
            liste.addFirst(notification);
            while (liste.size() > MAX_PAR_UTILISATEUR) {
                liste.removeLast();
            }
        }
        return notification;
    }

    public List<Notification> lister(String destinataire) {
        Deque<Notification> liste = parUtilisateur.get(destinataire);
        if (liste == null) {
            return List.of();
        }
        synchronized (liste) {
            return List.copyOf(liste);
        }
    }

    public long nonLues(String destinataire) {
        return lister(destinataire).stream().filter(n -> !n.lue()).count();
    }

    public boolean marquerLue(String destinataire, long id) {
        Deque<Notification> liste = parUtilisateur.get(destinataire);
        if (liste == null) {
            return false;
        }
        synchronized (liste) {
            List<Notification> copie = new java.util.ArrayList<>(liste);
            for (int i = 0; i < copie.size(); i++) {
                if (copie.get(i).id() == id) {
                    copie.set(i, copie.get(i).marquerLue());
                    liste.clear();
                    liste.addAll(copie);
                    return true;
                }
            }
        }
        return false;
    }
}
