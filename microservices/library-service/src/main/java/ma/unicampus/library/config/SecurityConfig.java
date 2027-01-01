package ma.unicampus.library.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Serveur de ressources OAuth2 (S-03) et contrôle par rôle (S-06).
 * Signature, expiration, émetteur et audience du jeton sont vérifiés par
 * Spring d'après la configuration partagée du config-service.
 * La première règle qui correspond à l'URL s'applique : l'ordre compte.
 */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securite(HttpSecurity http, JwtAuthenticationConverter convertisseur) throws Exception {
        return http
                // Pas de cookie ni de session : le CSRF ne s'applique pas à un jeton Bearer.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/v3/api-docs/**",
                                "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // SERVICE : rôle technique des appels entre services (S-04).
                        .requestMatchers(HttpMethod.GET, "/api/v1/statistiques/**").hasAnyRole("SERVICE", "ADMIN",
                                "RESPONSABLE_FILIERE", "SCOLARITE", "COMPTABLE", "BIBLIOTHECAIRE")
                        .requestMatchers("/api/v1/ouvrages/*/prets").hasRole("BIBLIOTHECAIRE")
                        .requestMatchers("/api/v1/reservations/**").hasAnyRole("ETUDIANT", "BIBLIOTHECAIRE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/**").hasAnyRole("ETUDIANT", "BIBLIOTHECAIRE")
                        .requestMatchers("/api/v1/**").hasRole("BIBLIOTHECAIRE")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(convertisseur)))
                .build();
    }
}
