package ma.unicampus.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.RedirectServerAuthenticationEntryPoint;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
public class Securite {
    private static final String ISSUER = "http://localhost:8180/realms/unicampus";
    private static final String OIDC = "/protocol/openid-connect/";
    private static final String INTERNE = "http://keycloak:8080/realms/unicampus" + OIDC;

    @Bean
    InMemoryReactiveClientRegistrationRepository clients(@Value("${WEB_CLIENT_SECRET}") String secret) {
        return new InMemoryReactiveClientRegistrationRepository(ClientRegistration.withRegistrationId("keycloak")
                // Le scope par défaut campus-api porte déjà l’adresse et les identifiants.
                .clientId("unicampus-web").clientSecret(secret).scope("openid")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("https://localhost:8443/login/oauth2/code/keycloak")
                .issuerUri(ISSUER).authorizationUri(ISSUER + OIDC + "auth")
                .tokenUri(INTERNE + "token").jwkSetUri(INTERNE + "certs")
                .userInfoUri(INTERNE + "userinfo").userNameAttributeName("sub").build());
    }

    @Bean @Order(1)
    SecurityWebFilterChain api(ServerHttpSecurity http) {
        return http.securityMatcher(ServerWebExchangeMatchers.pathMatchers("/*/api/**", "/actuator/**"))
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(a -> a.pathMatchers(HttpMethod.GET,
                                "/actuator/health", "/actuator/prometheus").permitAll()
                        .pathMatchers("/*/api/v1/**").authenticated().anyExchange().denyAll())
                .oauth2ResourceServer(o -> o.jwt(withDefaults())).build();
    }

    @Bean
    SecurityWebFilterChain web(ServerHttpSecurity http) {
        return http.authorizeExchange(a -> a.pathMatchers("/core/interne/**").denyAll()
                        .pathMatchers("/core", "/core/**").authenticated()
                        .pathMatchers("/", "/oauth2/**", "/login/**").permitAll().anyExchange().denyAll())
                .exceptionHandling(e -> e.authenticationEntryPoint(
                        new RedirectServerAuthenticationEntryPoint("/oauth2/authorization/keycloak")))
                // Les POST du WAR sont protégés par le jeton de session de CsrfFilter.
                .csrf(csrf -> csrf.requireCsrfProtectionMatcher(ServerWebExchangeMatchers.pathMatchers("/logout")))
                .oauth2Login(withDefaults()).oauth2Client(withDefaults())
                .build();
    }
}
