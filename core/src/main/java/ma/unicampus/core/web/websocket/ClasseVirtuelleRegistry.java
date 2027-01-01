package ma.unicampus.core.web.websocket;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Présence et historique de chat par séance, en mémoire.
 * La persistance base de données reste à brancher avec E1.
 */
public class ClasseVirtuelleRegistry {

    public record Message(String auteur, String texte, Instant date) {
    }

    private static final int MAX_HISTORIQUE = 100;

    private final Map<Long, Set<String>> presentsParSeance = new ConcurrentHashMap<>();
    private final Map<Long, Deque<Message>> historiqueParSeance = new ConcurrentHashMap<>();

    public List<String> rejoindre(Long seanceId, String utilisateur) {
        Set<String> presents = presentsParSeance.computeIfAbsent(seanceId, id -> ConcurrentHashMap.newKeySet());
        presents.add(utilisateur);
        return presents(seanceId);
    }

    public List<String> quitter(Long seanceId, String utilisateur) {
        Set<String> presents = presentsParSeance.get(seanceId);
        if (presents != null) {
            presents.remove(utilisateur);
        }
        return presents(seanceId);
    }

    public List<String> presents(Long seanceId) {
        Set<String> presents = presentsParSeance.getOrDefault(seanceId, Set.of());
        List<String> liste = new ArrayList<>(presents);
        liste.sort(String::compareToIgnoreCase);
        return liste;
    }

    public Message ajouterMessage(Long seanceId, String auteur, String texte) {
        String propre = texte == null ? "" : texte.trim();
        if (propre.isEmpty() || propre.length() > 500) {
            throw new IllegalArgumentException("Message vide ou trop long.");
        }
        Message message = new Message(auteur, propre, Instant.now());
        Deque<Message> historique = historiqueParSeance.computeIfAbsent(seanceId, id -> new ArrayDeque<>());
        synchronized (historique) {
            historique.addLast(message);
            while (historique.size() > MAX_HISTORIQUE) {
                historique.removeFirst();
            }
        }
        return message;
    }

    public List<Message> historique(Long seanceId) {
        Deque<Message> historique = historiqueParSeance.get(seanceId);
        if (historique == null) {
            return List.of();
        }
        synchronized (historique) {
            return List.copyOf(historique);
        }
    }
}
