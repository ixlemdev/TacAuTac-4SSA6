package com.tacautac.progression;

import com.tacautac.progression.client.FeignAuthInterceptor;
import com.tacautac.progression.client.ProfilFeignClient;
import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.SourceScore;
import com.tacautac.progression.dto.AnalyseResultatEvent;
import com.tacautac.progression.dto.GroupeDTO;
import com.tacautac.progression.kafka.ProgressionKafkaProducer;
import com.tacautac.progression.repository.AlerteRepository;
import com.tacautac.progression.repository.HistoriqueScoreRepository;
import com.tacautac.progression.repository.SuiviApprenantRepository;
import com.tacautac.progression.service.InactiviteScheduler;
import com.tacautac.progression.service.ProgressionService;
import feign.RequestTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProgressionSecurityAndSchedulerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProgressionService progressionService;

    @Autowired
    private InactiviteScheduler inactiviteScheduler;

    @Autowired
    private SuiviApprenantRepository suiviRepo;

    @Autowired
    private HistoriqueScoreRepository historiqueRepo;

    @Autowired
    private AlerteRepository alerteRepo;

    @MockitoBean
    private ProfilFeignClient profilFeignClient;

    @MockitoBean
    private ProgressionKafkaProducer kafkaProducer;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private OAuth2AuthorizedClientManager authorizedClientManager;

    @BeforeEach
    void setup() {
        alerteRepo.deleteAll();
        historiqueRepo.deleteAll();
        suiviRepo.deleteAll();

        progressionService.enregistrerAnalyse(AnalyseResultatEvent.builder()
                .analyseId("sec-1")
                .apprenantId("a1")
                .langue(Langue.FR)
                .contexte(SourceScore.ENTRAINEMENT)
                .scoreGlobal(70.0)
                .build());
    }

    @Test
    void healthEtSwagger_sontPublics() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void sansToken_retourne401() throws Exception {
        mockMvc.perform(get("/api/progression/apprenants/a1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void apprenant_neVoitQueSaPropreProgression() throws Exception {
        // Son propre suivi -> 200
        mockMvc.perform(get("/api/progression/apprenants/a1")
                        .with(jwt()
                                .jwt(j -> j.subject("a1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_APPRENANT"))))
                .andExpect(status().isOk());

        // Suivi d'un autre apprenant -> 403
        mockMvc.perform(get("/api/progression/apprenants/autre-user")
                        .with(jwt()
                                .jwt(j -> j.subject("a1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_APPRENANT"))))
                .andExpect(status().isForbidden());

        // Synthèse de groupe réservée au formateur -> 403
        mockMvc.perform(get("/api/progression/groupes/1")
                        .with(jwt()
                                .jwt(j -> j.subject("a1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_APPRENANT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void formateur_accedeAuxGroupesEtAuxApprenants() throws Exception {
        when(profilFeignClient.getGroupeMembres(1L)).thenReturn(Collections.emptyList());
        when(profilFeignClient.rechercherGroupes("formateur-1", "a1")).thenReturn(List.of(new GroupeDTO(1L, "formateur-1")));
        when(profilFeignClient.rechercherGroupes("formateur-1", null)).thenReturn(List.of(new GroupeDTO(1L, "formateur-1")));

        mockMvc.perform(get("/api/progression/apprenants/a1")
                        .with(jwt()
                                .jwt(j -> j.subject("formateur-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_FORMATEUR"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/progression/groupes/1")
                        .with(jwt()
                                .jwt(j -> j.subject("formateur-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_FORMATEUR"))))
                .andExpect(status().isOk());
    }

    @Test
    void formateur_neVoitPasLesApprenantsDesAutresGroupes() throws Exception {
        var autre = jwt().jwt(j -> j.subject("formateur-2")).authorities(new SimpleGrantedAuthority("ROLE_FORMATEUR"));
        mockMvc.perform(get("/api/progression/apprenants/a1").with(autre)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/progression/groupes/1").with(autre)).andExpect(status().isForbidden());

        // MS1 arrêté : on ne peut pas vérifier le groupe
        when(profilFeignClient.rechercherGroupes("formateur-2", "a1")).thenReturn(null);
        mockMvc.perform(get("/api/progression/apprenants/a1").with(autre)).andExpect(status().isServiceUnavailable());
    }

    @Test
    void parametreInvalide_retourne400() throws Exception {
        var moi = jwt().jwt(j -> j.subject("a1")).authorities(new SimpleGrantedAuthority("ROLE_APPRENANT"));
        mockMvc.perform(get("/api/progression/apprenants/a1?langue=XX").with(moi)).andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/progression/apprenants/a1/historique?critere=xx").with(moi)).andExpect(status().isBadRequest());
    }

    @Test
    void feignAuthInterceptor_injecteTokenService() {
        ClientRegistration reg = ClientRegistration.withRegistrationId("keycloak-service")
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .clientId("progression-service")
                .tokenUri("http://localhost:8180/realms/tacautac/protocol/openid-connect/token")
                .build();
        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "service-token-xyz",
                Instant.now(),
                Instant.now().plusSeconds(300));
        when(authorizedClientManager.authorize(any()))
                .thenReturn(new OAuth2AuthorizedClient(reg, "progression-service", token));

        @SuppressWarnings("unchecked")
        ObjectProvider<OAuth2AuthorizedClientManager> provider =
                org.mockito.Mockito.mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(authorizedClientManager);

        FeignAuthInterceptor interceptor = new FeignAuthInterceptor(provider);
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION))
                .containsExactly("Bearer service-token-xyz");
    }

    @Test
    void schedulerInactivite_creeAlerteApres14Jours() {
        var suivi = suiviRepo.findByApprenantIdAndLangue("a1", Langue.FR).orElseThrow();
        suivi.setDerniereActivite(LocalDateTime.now().minusDays(15));
        suiviRepo.save(suivi);

        inactiviteScheduler.verifierInactiviteApprenants();

        assertThat(alerteRepo.findBySuivi_ApprenantIdAndTraitee("a1", false))
                .anyMatch(a -> a.getType().name().equals("INACTIVITE"));
    }
}
