package com.tacautac.gateway;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/** Mode normal (Keycloak). Le decodeur est simule : le jeton est un nom de role. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SecuriteTests {

    @Autowired
    private WebTestClient client;
    @MockitoBean
    private ReactiveJwtDecoder decodeur;

    @DynamicPropertySource
    static void adresses(DynamicPropertyRegistry registre) {
        FauxService.declarer(registre);
    }

    @BeforeEach
    void simulerKeycloak() {
        when(decodeur.decode(anyString())).thenAnswer(appel -> {
            String role = appel.getArgument(0);
            return role.equals("FAUX")
                    ? Mono.error(new BadJwtException("signature invalide"))
                    : Mono.just(Jwt.withTokenValue(role).header("alg", "none").subject("utilisateur-1")
                            .claim("realm_access", Map.of("roles", List.of(role))).build());
        });
    }

    @Test
    void sansJetonValideLaRequeteNArrivePasAuService() {
        FauxService.APPELS.clear();
        client.get().uri("/api/notifications").exchange().expectStatus().isUnauthorized();
        client.post().uri("/api/seances").exchange().expectStatus().isUnauthorized();
        appeler("/api/notifications", "FAUX").expectStatus().isUnauthorized();
        assertThat(FauxService.APPELS).isEmpty();
    }

    @Test
    void leJetonEstTransmisAuService() {
        appeler("/api/notifications", "APPRENANT").expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Bearer APPRENANT");
    }

    @Test
    void actuatorEstReserveALAdminSaufLaSante() {
        client.get().uri("/actuator/info").exchange().expectStatus().isOk();
        appeler("/actuator/gateway/routes", "APPRENANT").expectStatus().isForbidden();
        appeler("/actuator/gateway/routes", "ADMIN").expectStatus().isOk();
    }

    @Test
    void lePortailSwaggerEstPublic() {
        client.get().uri("/v3/api-docs/swagger-config").exchange().expectStatus().isOk();
        FauxService.APPELS.clear();
        client.get().uri("/docs/notification").exchange().expectStatus().isOk();
        assertThat(FauxService.APPELS).containsExactly("/v3/api-docs");
        client.get().uri("/swagger-ui.html").exchange().expectStatus().is3xxRedirection();
    }

    private WebTestClient.ResponseSpec appeler(String url, String jeton) {
        return client.get().uri(url).headers(h -> h.setBearerAuth(jeton)).exchange();
    }
}
