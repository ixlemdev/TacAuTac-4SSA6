package com.tacautac.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class ProfilDevTests {

    @Autowired
    private WebTestClient client;

    @DynamicPropertySource
    static void adresses(DynamicPropertyRegistry registre) {
        FauxService.declarer(registre);
    }

    @Test
    void aucunJetonNEstDemande() {
        client.get().uri("/api/notifications").exchange().expectStatus().isOk()
                .expectBody(String.class).isEqualTo("sans jeton");
    }
}
