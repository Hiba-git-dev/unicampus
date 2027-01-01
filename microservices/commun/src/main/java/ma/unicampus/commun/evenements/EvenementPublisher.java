package ma.unicampus.commun.evenements;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Enregistre l'événement dans la transaction métier (modèle "outbox").
 * {@link EvenementRelais} l'envoie ensuite : si le broker est arrêté,
 * l'événement attend en base au lieu d'être perdu.
 */
public class EvenementPublisher {

    private final JdbcTemplate jdbc;
    private final ObjectMapper json;

    public EvenementPublisher(JdbcTemplate jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void publier(String type, Map<String, ?> donnees) {
        try {
            jdbc.update("INSERT INTO evenements_sortants (event_id, type, payload) VALUES (?, ?, ?)",
                    UUID.randomUUID().toString(), type, json.writeValueAsString(donnees));
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("Événement non sérialisable : " + type, e);
        }
    }
}
