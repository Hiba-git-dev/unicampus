package ma.unicampus.core.service;

import jakarta.annotation.Resource;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import jakarta.jms.DeliveryMode;
import jakarta.jms.JMSContext;
import jakarta.jms.Topic;

import java.util.logging.Level;
import java.util.logging.Logger;

@Stateless
public class EvenementMetierPublisher {

    private static final Logger LOGGER = Logger.getLogger(EvenementMetierPublisher.class.getName());

    @Inject
    @jakarta.jms.JMSConnectionFactory("java:/jms/CampusCF")
    private JMSContext jmsContext;

    @Resource(lookup = "java:/jms/topic/UniCampusEvents")
    private Topic evenementsTopic;

    @TransactionAttribute(TransactionAttributeType.REQUIRES_NEW)
    public void publier(String typeEvenement, String payloadJson) {
        if (jmsContext == null || evenementsTopic == null) {
            LOGGER.log(Level.INFO, "Événement métier [{0}] (JMS non configuré) : {1}",
                    new Object[]{typeEvenement, payloadJson});
            return;
        }
        jmsContext.createProducer()
                .setDeliveryMode(DeliveryMode.PERSISTENT)
                .setProperty("eventType", typeEvenement)
                .send(evenementsTopic, payloadJson);
    }
}
