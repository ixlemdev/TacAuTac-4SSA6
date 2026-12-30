package com.tacautac.notification;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Mode normal (Keycloak). La signature n'est pas vérifiée ici : le décodeur est simulé, le jeton est un nom de rôle. */
@SpringBootTest
@AutoConfigureMockMvc
class SecuriteTests {

    private static final String URL = "/api/notifications";

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private JwtDecoder decodeur;

    @BeforeEach
    void simulerKeycloak() {
        when(decodeur.decode(anyString())).thenAnswer(appel -> {
            String role = appel.getArgument(0);
            if (role.equals("FAUX")) {
                throw new BadJwtException("signature invalide");
            }
            return Jwt.withTokenValue(role).header("alg", "none").subject("utilisateur-1")
                    .claim("realm_access", Map.of("roles", List.of(role))).build();
        });
    }

    @Test
    void sansJetonValideLaReponseEst401() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).header(HttpHeaders.AUTHORIZATION, "Bearer FAUX")).andExpect(status().isUnauthorized());
        // les en-têtes du profil dev n'ouvrent rien en mode normal
        mvc.perform(get(URL).header("X-Utilisateur-Id", "utilisateur-1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/h2-console")).andExpect(status().isUnauthorized());
    }

    @Test
    void lesRolesDuJetonSontAppliques() throws Exception {
        appeler(URL, "FORMATEUR", 200);
        appeler(URL + "/rappel", "FORMATEUR", 403);
        appeler(URL + "/rappel", "APPRENANT", 404);
        appeler("/actuator/metrics", "APPRENANT", 403);
        appeler("/actuator/metrics", "ADMIN", 200);
    }

    @Test
    void laDocumentationEtLaSanteSontPubliques() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    private void appeler(String url, String role, int attendu) throws Exception {
        mvc.perform(get(url).header(HttpHeaders.AUTHORIZATION, "Bearer " + role)).andExpect(status().is(attendu));
    }
}
