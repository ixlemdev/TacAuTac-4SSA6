package com.tacautac.notification.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/**
 * MS6 appelle MS1 en son propre nom (rôle SERVICE), pas au nom d'un utilisateur :
 * l'appel part d'un message Kafka ou d'une tâche planifiée, sans jeton d'utilisateur.
 */
@Configuration
public class FeignConfig {

    private static final String SERVICE = "notification-service";

    @Bean
    @Profile("dev")
    public RequestInterceptor identiteDev() {
        return requete -> requete.header("X-Utilisateur-Id", SERVICE).header("X-Utilisateur-Roles", "SERVICE");
    }

    // demande un jeton à Keycloak (client credentials), puis le réutilise jusqu'à son expiration
    @Bean
    @Profile("!dev")
    public RequestInterceptor jetonDeService(OAuth2AuthorizedClientManager gestionnaire) {
        return requete -> {
            OAuth2AuthorizedClient client = gestionnaire.authorize(
                    OAuth2AuthorizeRequest.withClientRegistrationId("keycloak").principal(SERVICE).build());
            if (client == null) {
                throw new IllegalStateException("Keycloak n'a pas donné de jeton de service");
            }
            requete.header("Authorization", "Bearer " + client.getAccessToken().getTokenValue());
        };
    }

    @Bean
    @Profile("!dev")
    public OAuth2AuthorizedClientManager gestionnaireJetons(ClientRegistrationRepository clients,
                                                            OAuth2AuthorizedClientService jetons) {
        AuthorizedClientServiceOAuth2AuthorizedClientManager gestionnaire =
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(clients, jetons);
        gestionnaire.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return gestionnaire;
    }
}
