package ma.unicampus.library;

import ma.unicampus.commun.CommunConfig;
import ma.unicampus.commun.evenements.EvenementsConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

/** Microservice bibliothèque (F-15 à F-18). */
@SpringBootApplication
@Import({CommunConfig.class, EvenementsConfig.class})
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }
}
