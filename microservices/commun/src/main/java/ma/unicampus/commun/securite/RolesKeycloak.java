package ma.unicampus.commun.securite;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Transforme les rôles du realm Keycloak en rôles Spring (ROLE_xxx). */
@Configuration
public class RolesKeycloak {

    @Bean
    JwtAuthenticationConverter convertisseurJeton() {
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(RolesKeycloak::roles);
        return convertisseur;
    }

    /** Keycloak range les rôles dans {"realm_access": {"roles": [...]}}. */
    static Collection<GrantedAuthority> roles(Jwt jeton) {
        Map<String, Object> acces = jeton.getClaimAsMap("realm_access");
        if (acces == null || !(acces.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
