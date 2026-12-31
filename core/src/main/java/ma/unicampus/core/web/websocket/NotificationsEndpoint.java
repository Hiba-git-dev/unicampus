package ma.unicampus.core.web.websocket;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.ServerEndpoint;

import java.io.IOException;
import java.security.Principal;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket F-26 : notifications en temps réel par utilisateur.
 * À l'ouverture, l'historique récent est renvoyé ; le client peut
 * envoyer "lue:{id}" pour marquer une notification comme lue.
 */
@ServerEndpoint("/ws/notifications")
public class NotificationsEndpoint {

    private static final NotificationsRegistry REGISTRY = new NotificationsRegistry();
    private static final Map<String, Set<Session>> SESSIONS = new ConcurrentHashMap<>();

    public static NotificationsRegistry registry() {
        return REGISTRY;
    }

    /** Point d'entrée pour E3/JMS : publie et pousse en direct si connecté. */
    public static void publier(String destinataire, String type, String titre, String message, String lien) {
        NotificationsRegistry.Notification notification =
                REGISTRY.publier(destinataire, type, titre, message, lien);
        for (Session session : SESSIONS.getOrDefault(destinataire, Set.of())) {
            if (session.isOpen()) {
                envoyer(session, notificationJson(notification));
            }
        }
    }

    @OnOpen
    public void onOpen(Session session) throws IOException {
        Principal principal = session.getUserPrincipal();
        if (principal == null) {
            session.close();
            return;
        }
        session.getUserProperties().put("utilisateur", principal.getName());
        SESSIONS.computeIfAbsent(principal.getName(), u -> ConcurrentHashMap.newKeySet()).add(session);
        for (NotificationsRegistry.Notification notification : REGISTRY.lister(principal.getName())) {
            envoyer(session, notificationJson(notification));
        }
    }

    @OnMessage
    public void onMessage(String texte, Session session) {
        String utilisateur = (String) session.getUserProperties().get("utilisateur");
        if (utilisateur == null || texte == null || !texte.startsWith("lue:")) {
            return;
        }
        try {
            REGISTRY.marquerLue(utilisateur, Long.parseLong(texte.substring(4).trim()));
        } catch (NumberFormatException ignored) {
            // Identifiant invalide : ignoré.
        }
    }

    @OnClose
    public void onClose(Session session) {
        String utilisateur = (String) session.getUserProperties().get("utilisateur");
        if (utilisateur != null) {
            Set<Session> sessions = SESSIONS.get(utilisateur);
            if (sessions != null) {
                sessions.remove(session);
            }
        }
    }

    private static void envoyer(Session session, String json) {
        try {
            session.getBasicRemote().sendText(json);
        } catch (IOException ignored) {
            // Session fermée entre-temps.
        }
    }

    static String notificationJson(NotificationsRegistry.Notification n) {
        return "{\"type\":\"notification\",\"id\":" + n.id()
                + ",\"categorie\":\"" + echapper(n.type())
                + "\",\"titre\":\"" + echapper(n.titre())
                + "\",\"message\":\"" + echapper(n.message())
                + "\",\"lien\":" + (n.lien() == null ? "null" : "\"" + echapper(n.lien()) + "\"")
                + ",\"date\":\"" + n.date() + "\",\"lue\":" + n.lue() + "}";
    }

    private static String echapper(String valeur) {
        return valeur.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
