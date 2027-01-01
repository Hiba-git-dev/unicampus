package ma.unicampus.commun;

import ma.unicampus.commun.erreurs.ErreurHandler;
import ma.unicampus.commun.securite.RolesKeycloak;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

/** Briques partagées ; chaque service les active avec {@code @Import(CommunConfig.class)}. */
@Configuration
@EnableScheduling
@Import({ErreurHandler.class, RolesKeycloak.class, CorrelationFilter.class})
public class CommunConfig {

    /** Horloge injectée : les tests peuvent figer la date. */
    @Bean
    Clock horloge() {
        return Clock.system(ZoneId.of("Africa/Casablanca"));
    }
}
