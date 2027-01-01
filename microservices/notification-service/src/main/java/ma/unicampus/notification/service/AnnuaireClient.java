package ma.unicampus.notification.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.client.OAuth2ClientHttpRequestInterceptor;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/** Demande au cœur l'email d'un étudiant, avec un jeton client_credentials (S-04). */
@Component
public class AnnuaireClient {

    public record Contact(String email, String telephone) {
    }

    private final RestClient coeur;

    public AnnuaireClient(RestClient.Builder builder, ClientRegistrationRepository clients,
                          OAuth2AuthorizedClientService jetons, @Value("${unicampus.coeur.url}") String url) {
        var intercepteur = new OAuth2ClientHttpRequestInterceptor(
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(clients, jetons));
        intercepteur.setClientRegistrationIdResolver(requete -> "coeur");
        this.coeur = builder.baseUrl(url)
                .requestFactory(ClientHttpRequestFactoryBuilder.detect().build(ClientHttpRequestFactorySettings
                        .defaults().withConnectTimeout(Duration.ofSeconds(2)).withReadTimeout(Duration.ofSeconds(3))))
                .requestInterceptor(intercepteur)
                .build();
    }

    public Contact contact(Long etudiantId) {
        Contact contact = coeur.get().uri("/api/v1/etudiants/{id}", etudiantId).retrieve().body(Contact.class);
        if (contact == null || contact.email() == null) {
            throw new IllegalStateException("Étudiant " + etudiantId + " sans email.");
        }
        return contact;
    }
}
