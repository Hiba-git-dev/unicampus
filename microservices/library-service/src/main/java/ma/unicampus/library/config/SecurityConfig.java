package ma.unicampus.library.config;

import ma.unicampus.commun.securite.SecuriteHttp;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/** Droits par rôle (S-06). La première règle qui correspond s'applique : l'ordre compte. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http, JwtAuthenticationConverter convertisseur) throws Exception {
        return SecuriteHttp.commun(http, convertisseur)
                .authorizeHttpRequests(a -> a
                        // SERVICE : rôle technique des appels entre services (S-04).
                        .requestMatchers(HttpMethod.GET, "/api/v1/statistiques/**").hasAnyRole("SERVICE", "ADMIN",
                                "RESPONSABLE_FILIERE", "SCOLARITE", "COMPTABLE", "BIBLIOTHECAIRE")
                        .requestMatchers("/api/v1/ouvrages/*/prets").hasRole("BIBLIOTHECAIRE")
                        .requestMatchers("/api/v1/reservations/**").hasAnyRole("ETUDIANT", "BIBLIOTHECAIRE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/**").hasAnyRole("ETUDIANT", "BIBLIOTHECAIRE")
                        .requestMatchers("/api/v1/**").hasRole("BIBLIOTHECAIRE")
                        .anyRequest().denyAll())
                .build();
    }
}
