package ma.unicampus.tuition.config;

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
                        .requestMatchers(HttpMethod.GET, "/api/v1/statistiques/**").hasAnyRole("SERVICE", "ADMIN",
                                "RESPONSABLE_FILIERE", "SCOLARITE", "COMPTABLE", "BIBLIOTHECAIRE")
                        .requestMatchers("/api/v1/factures", "/api/v1/factures/impayes").hasRole("COMPTABLE")
                        .requestMatchers("/api/v1/factures/**", "/api/v1/etudiants/**")
                                .hasAnyRole("ETUDIANT", "COMPTABLE")
                        .anyRequest().denyAll())
                .build();
    }
}
