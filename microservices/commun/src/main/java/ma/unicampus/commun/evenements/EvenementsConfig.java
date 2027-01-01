package ma.unicampus.commun.evenements;

import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/** À importer par les services SQL qui publient des événements métier. */
@Configuration
@Import({EvenementPublisher.class, EvenementRelais.class})
public class EvenementsConfig {
}
