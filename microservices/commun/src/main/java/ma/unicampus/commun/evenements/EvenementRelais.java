package ma.unicampus.commun.evenements;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jms.JmsException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.jms.ConnectionFactory;
import java.util.List;
import java.util.Map;

/** Envoie les événements en attente vers le topic JMS de la plateforme. */
public class EvenementRelais {

    public static final String TOPIC = "UniCampusEvents";

    private static final Logger LOG = LoggerFactory.getLogger(EvenementRelais.class);

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final JmsTemplate topic;

    public EvenementRelais(JdbcTemplate jdbc, TransactionTemplate transaction, ConnectionFactory connexions) {
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.topic = new JmsTemplate(connexions);
        this.topic.setPubSubDomain(true);
        this.topic.setDeliveryPersistent(true);
    }

    @Scheduled(fixedDelayString = "${unicampus.evenements.delai:2000}")
    public void envoyer() {
        try {
            transaction.executeWithoutResult(t -> envoyerLot());
        } catch (JmsException e) {
            LOG.warn("Broker indisponible, événements conservés en base : {}", e.getMessage());
        }
    }

    private void envoyerLot() {
        // SKIP LOCKED : deux instances du service n'envoient pas le même événement.
        List<Map<String, Object>> lot = jdbc.queryForList("""
                SELECT id, event_id, type, payload FROM evenements_sortants
                WHERE envoye_le IS NULL ORDER BY id LIMIT 50 FOR UPDATE SKIP LOCKED""");
        for (Map<String, Object> e : lot) {
            topic.convertAndSend(TOPIC, e.get("payload"), message -> {
                message.setStringProperty("eventType", (String) e.get("type"));
                message.setStringProperty("eventId", (String) e.get("event_id"));
                return message;
            });
            jdbc.update("UPDATE evenements_sortants SET envoye_le = now() WHERE id = ?", e.get("id"));
        }
    }
}
