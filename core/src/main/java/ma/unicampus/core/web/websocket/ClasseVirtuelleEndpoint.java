package ma.unicampus.core.web.websocket;

import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;

import java.io.IOException;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket F-28/F-29 : présence en temps réel (appel automatique)
 * et chat enseignant-étudiants par séance.
 * Connexion authentifiée uniquement ; le contrôle d'inscription au
 * module attend l'identité Keycloak (E4) et le modèle E1.
 */
@ServerEndpoint("/ws/classe/{seanceId}")
public class ClasseVirtuelleEndpoint {

    private static final ClasseVirtuelleRegistry REGISTRY = new ClasseVirtuelleRegistry();
    private static final Map<Long, Set<Session>> SESSIONS = new ConcurrentHashMap<>();

    static ClasseVirtuelleRegistry registry() {
        return REGISTRY;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("seanceId") Long seanceId) throws IOException {
        Principal principal = session.getUserPrincipal();
        if (principal == null || seanceId == null) {
            session.close();
            return;
        }
        session.getUserProperties().put("seanceId", seanceId);
        session.getUserProperties().put("utilisateur", principal.getName());
        SESSIONS.computeIfAbsent(seanceId, id -> ConcurrentHashMap.newKeySet()).add(session);
        List<String> presents = REGISTRY.rejoindre(seanceId, principal.getName());
        for (ClasseVirtuelleRegistry.Message message : REGISTRY.historique(seanceId)) {
            envoyer(session, messageJson(message));
        }
        diffuser(seanceId, presenceJson(presents));
    }

    @OnMessage
    public void onMessage(String texte, Session session) {
        Long seanceId = (Long) session.getUserProperties().get("seanceId");
        String utilisateur = (String) session.getUserProperties().get("utilisateur");
        if (seanceId == null || utilisateur == null) {
            return;
        }
        try {
            ClasseVirtuelleRegistry.Message message = REGISTRY.ajouterMessage(seanceId, utilisateur, texte);
            diffuser(seanceId, messageJson(message));
        } catch (IllegalArgumentException ignored) {
            // Message vide ou trop long : ignoré.
        }
    }

    @OnClose
    public void onClose(Session session) {
        Long seanceId = (Long) session.getUserProperties().get("seanceId");
        String utilisateur = (String) session.getUserProperties().get("utilisateur");
        if (seanceId == null) {
            return;
        }
        Set<Session> sessions = SESSIONS.get(seanceId);
        if (sessions != null) {
            sessions.remove(session);
        }
        if (utilisateur != null) {
            diffuser(seanceId, presenceJson(REGISTRY.quitter(seanceId, utilisateur)));
        }
    }

    private void diffuser(Long seanceId, String json) {
        for (Session session : SESSIONS.getOrDefault(seanceId, Set.of())) {
            if (session.isOpen()) {
                envoyer(session, json);
            }
        }
    }

    private void envoyer(Session session, String json) {
        try {
            session.getBasicRemote().sendText(json);
        } catch (IOException ignored) {
            // Session fermée entre-temps.
        }
    }

    static String presenceJson(List<String> presents) {
        StringBuilder json = new StringBuilder("{\"type\":\"presence\",\"presents\":[");
        for (int i = 0; i < presents.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append('"').append(echapper(presents.get(i))).append('"');
        }
        return json.append("]}").toString();
    }

    static String messageJson(ClasseVirtuelleRegistry.Message message) {
        return "{\"type\":\"message\",\"auteur\":\"" + echapper(message.auteur())
                + "\",\"texte\":\"" + echapper(message.texte())
                + "\",\"date\":\"" + message.date() + "\"}";
    }

    private static String echapper(String valeur) {
        return valeur.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r");
    }
}
