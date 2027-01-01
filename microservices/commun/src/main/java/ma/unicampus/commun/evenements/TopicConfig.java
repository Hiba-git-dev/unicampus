package ma.unicampus.commun.evenements;

import jakarta.jms.ConnectionFactory;
import org.springframework.boot.autoconfigure.jms.DefaultJmsListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;

/**
 * À importer par les services qui écoutent le topic. L'abonnement est durable
 * (les messages attendent si le service est arrêté) et partagé (plusieurs
 * instances se répartissent les messages). Après 10 échecs : file DLQ.
 */
@Configuration
public class TopicConfig {

    @Bean
    DefaultJmsListenerContainerFactory topicDurable(DefaultJmsListenerContainerFactoryConfigurer configurateur,
                                                    ConnectionFactory connexions) {
        DefaultJmsListenerContainerFactory fabrique = new DefaultJmsListenerContainerFactory();
        configurateur.configure(fabrique, connexions);
        fabrique.setPubSubDomain(true);
        fabrique.setSubscriptionDurable(true);
        fabrique.setSubscriptionShared(true);
        return fabrique;
    }
}
