package ma.unicampus.notification.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.apache.activemq.artemis.api.core.SimpleString;
import org.apache.activemq.artemis.jms.client.ActiveMQSession;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.SessionCallback;
import org.springframework.jms.connection.SessionProxy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/** Lecture des compteurs du broker. Aucun message n'est reçu ou acquitté. */
@Component
public class MetriquesJms {
    private final JmsTemplate jms;
    private final Map<String, AtomicLong> files = Map.of("DLQ", new AtomicLong(),
            "notifications.temps-reel", new AtomicLong(), "stage.demandes", new AtomicLong());

    public MetriquesJms(JmsTemplate jms, MeterRegistry registre) {
        this.jms = jms;
        files.forEach((nom, taille) -> registre.gauge("campus.jms.messages",
                io.micrometer.core.instrument.Tags.of("queue", nom), taille));
    }

    @Scheduled(fixedDelay = 15000, initialDelay = 15000)
    public void mesurer() {
        jms.execute((SessionCallback<Void>) session -> {
            var cible = session instanceof SessionProxy proxy ? proxy.getTargetSession() : session;
            if (cible instanceof ActiveMQSession artemis) {
                for (var file : files.entrySet()) {
                    try {
                        var info = artemis.getCoreSession().queueQuery(SimpleString.of(file.getKey()));
                        file.getValue().set(info.isExists() ? info.getMessageCount() : 0);
                    } catch (org.apache.activemq.artemis.api.core.ActiveMQException ex) {
                        throw new IllegalStateException("Mesure Artemis indisponible", ex);
                    }
                }
            }
            return null;
        });
    }
}
