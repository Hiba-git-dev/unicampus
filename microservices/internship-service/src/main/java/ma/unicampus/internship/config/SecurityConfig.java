package ma.unicampus.internship.config;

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
                        .requestMatchers(HttpMethod.POST, "/api/v1/conventions").hasRole("ETUDIANT")
                        .requestMatchers(HttpMethod.GET, "/api/v1/conventions")
                                .hasAnyRole("SCOLARITE", "RESPONSABLE_FILIERE")
                        .requestMatchers("/api/v1/conventions/encadrees", "/api/v1/conventions/*/validation",
                                "/api/v1/conventions/*/evaluations").hasRole("ENSEIGNANT")
                        .requestMatchers("/api/v1/conventions/*/signature", "/api/v1/conventions/*/demarrage")
                                .hasRole("SCOLARITE")
                        .requestMatchers("/api/v1/conventions/*/interruption").hasAnyRole("ENSEIGNANT", "SCOLARITE")
                        .requestMatchers(HttpMethod.GET, "/api/v1/**")
                                .hasAnyRole("ETUDIANT", "ENSEIGNANT", "SCOLARITE", "RESPONSABLE_FILIERE")
                        .anyRequest().denyAll())
                .build();
    }
}
