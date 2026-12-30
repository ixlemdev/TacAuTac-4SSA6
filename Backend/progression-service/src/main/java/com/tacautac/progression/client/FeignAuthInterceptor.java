package com.tacautac.progression.client;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Intercepteur OpenFeign : injecte un token de service (client_credentials Keycloak)
 * pour les appels MS5 -> MS1 (profil-service), avec repli sur le JWT courant si disponible.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FeignAuthInterceptor implements RequestInterceptor {

    private static final String REGISTRATION_ID = "keycloak-service";
    private static final String PRINCIPAL_NAME = "progression-service";

    private final ObjectProvider<OAuth2AuthorizedClientManager> authorizedClientManagerProvider;

    @Override
    public void apply(RequestTemplate template) {
        String token = obtainServiceToken();
        if (token == null) {
            token = extractCurrentUserJwt();
        }
        if (token != null) {
            template.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
    }

    private String obtainServiceToken() {
        OAuth2AuthorizedClientManager manager = authorizedClientManagerProvider.getIfAvailable();
        if (manager == null) {
            return null;
        }
        try {
            OAuth2AuthorizeRequest request = OAuth2AuthorizeRequest
                    .withClientRegistrationId(REGISTRATION_ID)
                    .principal(PRINCIPAL_NAME)
                    .build();
            OAuth2AuthorizedClient client = manager.authorize(request);
            if (client != null && client.getAccessToken() != null) {
                return client.getAccessToken().getTokenValue();
            }
        } catch (Exception ex) {
            log.debug("[FeignAuth] Impossible d'obtenir un token de service Keycloak : {}", ex.getMessage());
        }
        return null;
    }

    private String extractCurrentUserJwt() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            return jwtAuth.getToken().getTokenValue();
        }
        return null;
    }
}
