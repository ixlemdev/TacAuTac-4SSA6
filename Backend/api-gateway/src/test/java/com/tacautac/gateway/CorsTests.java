package com.tacautac.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.reactive.server.WebTestClient;

/** Le navigateur demande d'abord la permission (OPTIONS), sans jeton. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CorsTests {

    @Autowired
    private WebTestClient client;

    @Test
    void leFrontEstAutorise() {
        demander("http://localhost:4200").expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:4200");
    }

    @Test
    void unAutreSiteEstRefuse() {
        demander("http://autre-site.test").expectStatus().isForbidden();
    }

    private WebTestClient.ResponseSpec demander(String origine) {
        return client.options().uri("/api/seances").header("Origin", origine)
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization").exchange();
    }
}
