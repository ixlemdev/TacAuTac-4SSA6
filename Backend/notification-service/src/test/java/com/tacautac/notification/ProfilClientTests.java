package com.tacautac.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.tacautac.notification.client.ProfilClient;
import com.tacautac.notification.dto.GroupeDto;
import com.tacautac.notification.exception.RessourceIntrouvableException;
import com.tacautac.notification.exception.ServiceIndisponibleException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Un petit serveur HTTP joue le rôle de Keycloak (/token) et de MS1 (/api). */
@SpringBootTest
class ProfilClientTests {

    private static final List<String> APPELS = new CopyOnWriteArrayList<>();
    private static final HttpServer SERVEUR = demarrer();
    private static volatile int statut;
    private static volatile String corps;

    @Autowired
    private ProfilClient profilClient;
    @Autowired
    private CircuitBreakerRegistry circuits;

    @DynamicPropertySource
    static void adresses(DynamicPropertyRegistry registre) {
        String base = "http://localhost:" + SERVEUR.getAddress().getPort();
        registre.add("spring.cloud.openfeign.client.config.profil-service.url", () -> base);
        registre.add("spring.security.oauth2.client.provider.keycloak.token-uri", () -> base + "/token");
    }

    @BeforeEach
    void preparer() {
        circuits.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        APPELS.clear();
    }

    @AfterAll
    static void arreter() {
        SERVEUR.stop(0);
    }

    @Test
    void appelleProfilServiceAvecUnJetonDeService() {
        repondre(200, "[{\"id\":1,\"nom\":\"G1\",\"formateurId\":\"form-1\"}]");

        assertThat(profilClient.groupesDuMembre("app-1")).containsExactly(new GroupeDto(1L, "form-1"));
        assertThat(APPELS).containsExactly("/api/groupes?membreId=app-1 Bearer jeton-de-service");
    }

    @Test
    void unProfilAbsentNEstPasUnePanne() {
        repondre(404, "{}");

        assertThatThrownBy(() -> profilClient.trouverProfil("inconnu"))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void apresCinqPannesLeCircuitSOuvre() {
        repondre(500, "{}");
        for (int i = 0; i < 7; i++) {
            assertThatThrownBy(() -> profilClient.trouverProfil("app-1"))
                    .isInstanceOf(ServiceIndisponibleException.class);
        }
        // circuit ouvert : les deux derniers appels ne sont pas partis
        assertThat(APPELS).hasSize(5);
    }

    private static void repondre(int nouveauStatut, String nouveauCorps) {
        statut = nouveauStatut;
        corps = nouveauCorps;
    }

    private static HttpServer demarrer() {
        try {
            HttpServer serveur = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            serveur.createContext("/token", echange -> envoyer(echange, 200,
                    "{\"access_token\":\"jeton-de-service\",\"token_type\":\"Bearer\",\"expires_in\":300}"));
            serveur.createContext("/api", echange -> {
                APPELS.add(echange.getRequestURI() + " " + echange.getRequestHeaders().getFirst("Authorization"));
                envoyer(echange, statut, corps);
            });
            serveur.start();
            return serveur;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void envoyer(HttpExchange echange, int statut, String corps) throws IOException {
        byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
        echange.getResponseHeaders().add("Content-Type", "application/json");
        echange.sendResponseHeaders(statut, octets.length);
        echange.getResponseBody().write(octets);
        echange.close();
    }
}
