package com.tacautac.contenu;

import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Mode normal (Keycloak). La signature n'est pas vérifiée ici : le décodeur est simulé, le jeton est un nom de rôle. */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureObservability(tracing = false)
class SecuriteTests {

    private static final String PARCOURS = "{\"titre\":\"P\",\"langue\":\"FR\",\"niveauCible\":\"B2\"}";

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
        for (String url : List.of("/api/sujets", "/api/sujets/tirage?langue=FR&niveau=B2", "/api/parcours",
                "/api/parcours/1", "/api/exercices/recommandes?critere=LEXIQUE&niveau=B2", "/h2-console",
                "/actuator/metrics")) {
            mvc.perform(get(url)).andExpect(status().isUnauthorized())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
        mvc.perform(get("/api/sujets").header(HttpHeaders.AUTHORIZATION, "Bearer FAUX"))
                .andExpect(status().isUnauthorized());
        // les en-têtes du profil dev n'ouvrent rien en mode normal
        mvc.perform(get("/api/sujets").header("X-Utilisateur-Id", "x").header("X-Utilisateur-Roles", "ADMIN"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/sujets/1")).andExpect(status().isUnauthorized());
    }

    /** seance-service appelle ce endpoint sans jeton. */
    @Test
    void leDetailDUnSujetEstOuvert() throws Exception {
        mvc.perform(get("/api/sujets/1")).andExpect(status().isOk());
    }

    @Test
    void lesRolesDuJetonSontAppliques() throws Exception {
        appeler(get("/api/sujets"), "APPRENANT", 200);
        // examen-service relaie le jeton de l'apprenant
        appeler(get("/api/sujets/tirage?langue=FR&niveau=B2&certification=DELF"), "APPRENANT", 200);
        appeler(get("/api/sujets/tirage?langue=FR&niveau=B2"), "SERVICE", 200);
        for (String role : List.of("APPRENANT", "ADMIN", "SERVICE")) {
            appeler(post("/api/parcours"), role, 403);
        }
        appeler(delete("/api/sujets/1"), "APPRENANT", 403);
        appeler(delete("/api/sujets/1"), "FORMATEUR", 403);
        appeler(get("/actuator/metrics"), "APPRENANT", 403);
        appeler(get("/actuator/metrics"), "ADMIN", 200);
    }

    @Test
    void lAuteurEstLeSubDuJeton() throws Exception {
        mvc.perform(post("/api/parcours").contentType(MediaType.APPLICATION_JSON).content(PARCOURS)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer FORMATEUR"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.formateurId", is("utilisateur-1")));
    }

    @Test
    void laDocumentationEtLaSanteSontPubliques() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme", is("bearer")))
                .andExpect(jsonPath("$.paths['/api/sujets'].post.responses.401").exists())
                .andExpect(jsonPath("$.paths['/api/sujets'].post.responses.400.content['application/problem+json']")
                        .exists());
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    private void appeler(MockHttpServletRequestBuilder requete, String role, int attendu) throws Exception {
        mvc.perform(requete.contentType(MediaType.APPLICATION_JSON).content(PARCOURS)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + role)).andExpect(status().is(attendu));
    }
}
