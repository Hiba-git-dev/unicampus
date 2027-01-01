package ma.unicampus.tuition;

import ma.unicampus.commun.CommunConfig;
import ma.unicampus.commun.evenements.EvenementsConfig;
import ma.unicampus.commun.evenements.TopicConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;

/** Microservice frais de scolarité (F-22 à F-24). */
@SpringBootApplication
@ConfigurationPropertiesScan
@Import({CommunConfig.class, EvenementsConfig.class, TopicConfig.class})
public class TuitionApplication {

    public static void main(String[] args) {
        SpringApplication.run(TuitionApplication.class, args);
    }
}
