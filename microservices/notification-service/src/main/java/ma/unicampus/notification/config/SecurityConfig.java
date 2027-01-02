package ma.unicampus.notification.config;

import ma.unicampus.commun.securite.SecuriteHttp;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/** Tout utilisateur connecté consulte ses propres notifications. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http, JwtAuthenticationConverter convertisseur) throws Exception {
        return SecuriteHttp.commun(http, convertisseur)
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/v1/notifications/**").hasAnyRole("ADMIN", "ETUDIANT",
                                "ENSEIGNANT", "RESPONSABLE_FILIERE", "SCOLARITE", "COMPTABLE", "BIBLIOTHECAIRE")
                        .anyRequest().denyAll())
                .build();
    }
}
