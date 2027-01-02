package ma.unicampus.commun.securite;

import jakarta.servlet.DispatcherType;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

/**
 * Réglages identiques pour tous les services (S-03). Signature, expiration,
 * émetteur et audience du jeton sont vérifiés par Spring d'après la
 * configuration partagée. Chaque service ajoute ensuite ses règles de rôle.
 */
public final class SecuriteHttp {

    private SecuriteHttp() {
    }

    public static HttpSecurity commun(HttpSecurity http, JwtAuthenticationConverter convertisseur) throws Exception {
        return http
                // Pas de cookie ni de session : le CSRF ne s'applique pas à un jeton Bearer.
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(convertisseur)))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/prometheus",
                                "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/index.html",
                                "/swagger-ui.html/scalar.js").permitAll());
    }
}
