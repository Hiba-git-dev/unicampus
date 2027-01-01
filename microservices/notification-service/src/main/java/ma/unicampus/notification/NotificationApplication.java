package ma.unicampus.notification;

import ma.unicampus.commun.CommunConfig;
import ma.unicampus.commun.evenements.TopicConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/** Microservice notifications (F-25 à F-27). */
@SpringBootApplication
@Import({CommunConfig.class, TopicConfig.class})
public class NotificationApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationApplication.class, args);
    }
}
