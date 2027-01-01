package ma.unicampus.internship;

import ma.unicampus.commun.CommunConfig;
import ma.unicampus.commun.evenements.EvenementsConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;

/** Microservice stages (F-19 à F-21). */
@SpringBootApplication
@ConfigurationPropertiesScan
@Import({CommunConfig.class, EvenementsConfig.class})
public class InternshipApplication {

    public static void main(String[] args) {
        SpringApplication.run(InternshipApplication.class, args);
    }
}
