package com.tacautac.seance;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.tacautac.seance.client.ContenuClient;
import com.tacautac.seance.client.ProfilClient;
import com.tacautac.seance.config.Ids;
import com.tacautac.seance.dto.GroupeDto;
import com.tacautac.seance.dto.ProfilDto;
import com.tacautac.seance.dto.SujetDto;
import com.tacautac.seance.entity.Langue;
import com.tacautac.seance.entity.NiveauCecrl;
import com.tacautac.seance.exception.ServiceIndisponibleException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/** Qui peut faire quoi. MS1 et MS2 sont simules, les jetons aussi. */
@SpringBootTest(properties = "tacautac.stockage.dossier-audio=target/audio-tests")
@AutoConfigureMockMvc
@Transactional
class SecuriteTests {

    private static final RequestPostProcessor SARA = jeton(Ids.APPRENANT_1, "APPRENANT");
    private static final RequestPostProcessor AUTRE = jeton(Ids.APPRENANT_2, "APPRENANT");
    private static final RequestPostProcessor FORMATEUR = jeton(Ids.FORMATEUR_1, "FORMATEUR");
    private static final RequestPostProcessor ADMIN = jeton(Ids.ADMIN_1, "ADMIN");
    private static final RequestPostProcessor MS_IA = jeton("analyse-service", "SERVICE");

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ProfilClient profilClient;
    @MockitoBean
    private ContenuClient contenuClient;

    @BeforeEach
    void simulerLesAutresServices() {
        when(profilClient.trouverProfil(anyString())).thenAnswer(appel -> new ProfilDto(appel.getArgument(0),
                "Test", "Sara", Langue.FR, NiveauCecrl.B2, null, true));
        when(contenuClient.trouverSujet(any())).thenAnswer(appel -> new SujetDto(appel.getArgument(0),
                "Le télétravail", Langue.FR, NiveauCecrl.B2, "Parlez.", 60, true));
        when(profilClient.groupesCommuns(anyString(), anyString())).thenReturn(List.of());
    }

    @Test
    void sansJeton401EtDocumentationPublique() throws Exception {
        mvc.perform(get("/api/seances")).andExpect(status().isUnauthorized());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
        mvc.perform(get("/actuator/metrics").with(SARA)).andExpect(status().isForbidden());
    }

    @Test
    void seulUnApprenantDemarreUneSeanceEtElleEstASonNom() throws Exception {
        mvc.perform(creation("{\"sujetId\":50}").with(FORMATEUR)).andExpect(status().isForbidden());
        // un apprenantId envoye dans la requete est ignore
        mvc.perform(creation("{\"sujetId\":50,\"apprenantId\":\"quelqu-un-d-autre\"}").with(SARA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.apprenantId").value(Ids.APPRENANT_1))
                .andExpect(jsonPath("$.contexte").value("ENTRAINEMENT"));
    }

    @Test
    void uneSeanceDExamenGardeLIdentifiantDeLExamen() throws Exception {
        mvc.perform(creation("{\"sujetId\":51,\"examenId\":7}").with(SARA)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.contexte").value("EXAMEN")).andExpect(jsonPath("$.examenId").value(7));
    }

    @Test
    void unApprenantNeToucheQuASesSeances() throws Exception {
        int id = nouvelleSeance();
        mvc.perform(get("/api/seances/" + id).with(SARA)).andExpect(status().isOk());
        mvc.perform(get("/api/seances/" + id).with(AUTRE)).andExpect(status().isForbidden());
        mvc.perform(get("/api/seances").param("apprenantId", Ids.APPRENANT_1).with(AUTRE))
                .andExpect(status().isForbidden());
        mvc.perform(depot(id).with(AUTRE)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/seances/" + id).with(AUTRE)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/seances/" + id).with(SARA)).andExpect(status().isNoContent());
    }

    @Test
    void lHistoriqueEstPagineEtLimiteAMesSeances() throws Exception {
        nouvelleSeance();
        mvc.perform(get("/api/seances?size=1").with(SARA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].apprenantId").value(Ids.APPRENANT_1))
                .andExpect(jsonPath("$.page.size").value(1));
        // les donnees de demonstration contiennent aussi des seances d'un autre apprenant : l'ADMIN voit tout
        mvc.perform(get("/api/seances").with(ADMIN)).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.apprenantId == '" + Ids.APPRENANT_2 + "')]").isNotEmpty());
        mvc.perform(get("/api/seances?size=0").with(SARA)).andExpect(status().isBadRequest());
    }

    @Test
    void leFormateurLitSeulementLesApprenantsDeSesGroupes() throws Exception {
        int id = nouvelleSeance();
        mvc.perform(get("/api/seances/" + id).with(FORMATEUR)).andExpect(status().isForbidden());
        when(profilClient.groupesCommuns(Ids.FORMATEUR_1, Ids.APPRENANT_1))
                .thenReturn(List.of(new GroupeDto(1L, "Groupe B2")));
        mvc.perform(get("/api/seances/" + id).with(FORMATEUR)).andExpect(status().isOk());
        // lire n'est pas supprimer
        mvc.perform(delete("/api/seances/" + id).with(FORMATEUR)).andExpect(status().isForbidden());
        when(profilClient.groupesCommuns(anyString(), anyString()))
                .thenThrow(new ServiceIndisponibleException("profil-service", null));
        mvc.perform(get("/api/seances/" + id).with(FORMATEUR)).andExpect(status().isServiceUnavailable());
    }

    @Test
    void lAudioEstLuParSonAuteurEtParMsIa() throws Exception {
        String reponse = mvc.perform(depot(nouvelleSeance()).with(SARA)).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        String url = "/api/enregistrements/" + JsonPath.read(reponse, "$.id");
        mvc.perform(get(url + "/audio").with(SARA)).andExpect(status().isOk())
                .andExpect(content().contentType("audio/webm")).andExpect(content().string("son"));
        mvc.perform(get(url + "/audio").with(MS_IA)).andExpect(status().isOk());
        mvc.perform(get(url + "/audio").with(AUTRE)).andExpect(status().isForbidden());
        // MS-IA n'a besoin que du son
        mvc.perform(get(url).with(MS_IA)).andExpect(status().isForbidden());
        mvc.perform(delete(url).with(SARA)).andExpect(status().isNoContent());
        mvc.perform(get(url + "/audio").with(SARA)).andExpect(status().isNotFound());
    }

    @Test
    void cloreUneSeance() throws Exception {
        String url = "/api/seances/" + nouvelleSeance() + "/statut";
        mvc.perform(statut(url, "ANALYSEE").with(SARA)).andExpect(status().isConflict());
        mvc.perform(statut(url, "TERMINEE").with(AUTRE)).andExpect(status().isForbidden());
        mvc.perform(statut(url, "TERMINEE").with(SARA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.dateFin").isNotEmpty());
    }

    private int nouvelleSeance() throws Exception {
        String reponse = mvc.perform(creation("{\"sujetId\":60}").with(SARA)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }

    private static MockHttpServletRequestBuilder creation(String corps) {
        return post("/api/seances").contentType(MediaType.APPLICATION_JSON).content(corps);
    }

    private static MockHttpServletRequestBuilder statut(String url, String statut) {
        return patch(url).contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"" + statut + "\"}");
    }

    private static MockMultipartHttpServletRequestBuilder depot(int seanceId) {
        return (MockMultipartHttpServletRequestBuilder)
                multipart("/api/seances/" + seanceId + "/enregistrements")
                        .file(new MockMultipartFile("fichier", "voix.webm", "audio/webm", "son".getBytes()))
                        .param("dureeSec", "12");
    }

    private static RequestPostProcessor jeton(String id, String role) {
        return jwt().jwt(jeton -> jeton.subject(id)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
