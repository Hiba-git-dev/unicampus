package ma.unicampus.notification.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.JMSException;
import jakarta.jms.TextMessage;
import ma.unicampus.commun.evenements.EvenementRelais;
import ma.unicampus.notification.domain.Notification;
import ma.unicampus.notification.domain.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;

import java.time.Clock;

/** F-25 : chaque événement métier devient une notification enregistrée. */
@Component
public class EvenementListener {

    private static final Logger LOG = LoggerFactory.getLogger(EvenementListener.class);

    private final Redacteur redacteur;
    private final NotificationRepository notifications;
    private final ObjectMapper json;
    private final Clock horloge;

    public EvenementListener(Redacteur redacteur, NotificationRepository notifications, ObjectMapper json,
                             Clock horloge) {
        this.redacteur = redacteur;
        this.notifications = notifications;
        this.json = json;
        this.horloge = horloge;
    }

    /** Une exception rend le message au broker, qui réessaie puis le place dans la DLQ. */
    @JmsListener(destination = EvenementRelais.TOPIC, subscription = "notification-service",
            containerFactory = "topicDurable")
    public void recevoir(TextMessage message) throws JMSException, JsonProcessingException {
        String type = message.getStringProperty("eventType");
        if (type == null) {
            throw new IllegalArgumentException("Propriété eventType absente.");
        }
        JsonNode donnees = json.readTree(message.getText());
        Redacteur.Texte texte = redacteur.rediger(type, donnees).orElse(null);
        String email = donnees.path("destinataire").asText(null);
        Long etudiantId = donnees.hasNonNull("etudiantId") ? donnees.get("etudiantId").asLong() : null;
        if (texte == null || (email == null && etudiantId == null)) {
            LOG.warn("Événement {} ignoré : aucun texte ou destinataire individuel prévu", type);
            return;
        }
        // Le cœur n'envoie pas d'eventId : l'identifiant JMS prend le relais.
        String eventId = message.getStringProperty("eventId");
        try {
            notifications.insert(new Notification(eventId != null ? eventId : message.getJMSMessageID(),
                    email, etudiantId, type, texte.titre(), texte.message(), texte.lien(), horloge.instant()));
        } catch (DuplicateKeyException e) {
            LOG.info("Événement {} déjà traité", eventId);
        }
    }
}
