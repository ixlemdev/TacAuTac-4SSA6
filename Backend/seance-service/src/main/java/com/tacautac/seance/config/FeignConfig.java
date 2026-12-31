package com.tacautac.seance.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

/** Jeton de service (client credentials) ajoute aux appels vers MS1 et MS2. */
@Configuration
public class FeignConfig {

    public static final String SERVICE = "seance-service";

    @Bean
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
    public OAuth2AuthorizedClientManager gestionnaireJetons(ClientRegistrationRepository clients,
                                                            OAuth2AuthorizedClientService jetons) {
        AuthorizedClientServiceOAuth2AuthorizedClientManager gestionnaire =
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(clients, jetons);
        gestionnaire.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return gestionnaire;
    }
}
