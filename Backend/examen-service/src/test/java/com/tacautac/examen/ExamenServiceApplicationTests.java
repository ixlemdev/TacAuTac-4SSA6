package com.tacautac.examen;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import java.util.Map;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:exam;MODE=MySQL","spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.kafka.listener.auto-startup=false","eureka.client.enabled=false"})
@AutoConfigureMockMvc
class ExamenServiceApplicationTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired Resultats resultats;
    @Autowired Messages messages;
    @MockitoBean Catalogue catalogue;
    @MockitoBean Profils profils;

    RequestPostProcessor utilisateur(String id, String role) {
        return jwt().jwt(j -> j.subject(id).claim("realm_access", Map.of("roles",java.util.List.of(role))));
    }
    final RequestPostProcessor eleve=utilisateur("adam","APPRENANT");
    final RequestPostProcessor admin=utilisateur("admin","ADMIN");
    final String demande="{\"certification\":\"DELF\",\"langue\":\"FR\",\"niveauVise\":\"B2\"}";

    String creer() throws Exception {
        when(catalogue.tirer(any(),any(),any(),any())).thenReturn(Map.of("id",52));
        return mvc.perform(post("/api/examens").with(eleve).contentType("application/json").content(demande))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.examen.apprenantId").value("adam"))
            .andReturn().getResponse().getHeader("Location");
    }

    void changer(String url, String contenu) throws Exception {
        mvc.perform(patch(url+"/statut").with(eleve).contentType("application/json").content(contenu))
            .andExpect(status().isOk());
    }

    String evenement(String url, int audio, int score) {
        return """
            {"contexte":"EXAMEN","apprenantId":"adam","examenId":%s,"enregistrementId":%d,
             "analyseId":"uuid-%d","scoreGlobal":%d}
            """.formatted(url.substring(url.lastIndexOf('/')+1),audio,audio,score);
    }

    @Test void interfaceEtDocumentation() throws Exception {
        mvc.perform(get("/api/examens/demo/index.html")).andExpect(status().isOk());
        var doc=mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse();
        assertThat(mapper.readTree(doc.getContentAsByteArray()).get("paths").size()).isEqualTo(8);
    }

    @Test void accesEtTransitions() throws Exception {
        mvc.perform(get("/api/examens")).andExpect(status().isUnauthorized());
        var url=creer();
        mvc.perform(get(url).with(utilisateur("autre","APPRENANT"))).andExpect(status().isForbidden());
        mvc.perform(get(url).with(utilisateur("prof","FORMATEUR"))).andExpect(status().isForbidden());
        when(profils.groupes(eq("prof"),eq("adam"),any())).thenReturn(java.util.List.of(Map.of("id",1)));
        mvc.perform(get(url).with(utilisateur("prof","FORMATEUR"))).andExpect(status().isOk());
        when(profils.groupes(any(),any(),any())).thenThrow(new IllegalStateException());
        mvc.perform(get(url).with(utilisateur("prof","FORMATEUR"))).andExpect(status().isServiceUnavailable());
        mvc.perform(get(url).with(admin)).andExpect(status().isOk());
        mvc.perform(get("/api/examens").with(admin)).andExpect(jsonPath("$.total").isNumber());
        mvc.perform(get("/api/examens?size=0").with(eleve)).andExpect(status().isBadRequest());
        mvc.perform(patch(url+"/statut").with(eleve).contentType("application/json").content("{\"statut\":\"TERMINE\"}"))
            .andExpect(status().isConflict());
        changer(url,"{\"statut\":\"ANNULE\"}");
        mvc.perform(post(url+"/attestation").with(admin)).andExpect(status().isConflict());
    }

    @Test void catalogueEnPanne() throws Exception {
        when(catalogue.tirer(any(),any(),any(),any())).thenThrow(new IllegalStateException());
        mvc.perform(post("/api/examens").with(eleve).contentType("application/json").content(demande))
            .andExpect(status().isServiceUnavailable());
    }

    @Test void simulationEtVerification() throws Exception {
        var url=creer();
        changer(url,"{\"statut\":\"PASSAGE\"}");
        resultats.recevoir(evenement(url,22,80),"analyse.terminee");
        changer(url,"{\"statut\":\"EN_ANALYSE\",\"monologueId\":21,\"interactionId\":22}");
        mvc.perform(get(url+"/bilan").with(eleve)).andExpect(jsonPath("$.statut").value("EN_COURS"));
        resultats.recevoir(evenement(url,21,60),"analyse.terminee");
        resultats.recevoir(evenement(url,21,10),"analyse.terminee");
        mvc.perform(get(url+"/bilan").with(eleve)).andExpect(jsonPath("$.noteSur25").value(17.5))
            .andExpect(jsonPath("$.parties[0].score").value(60));
        assertThat(messages.findTop20ByTopicOrderById("examen.termine").stream()
            .filter(m -> url.endsWith("/"+m.examenId)).count()).isEqualTo(1);
        mvc.perform(post(url+"/attestation").with(eleve)).andExpect(status().isForbidden());
        var reponse=mvc.perform(post(url+"/attestation").with(admin)).andExpect(status().isCreated())
            .andReturn().getResponse();
        mvc.perform(post(url+"/attestation").with(admin)).andExpect(status().isConflict());
        String pdf=reponse.getHeader("Location");
        var bytes=mvc.perform(get(pdf).with(eleve)).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(bytes).startsWith("%PDF".getBytes());
        mvc.perform(get(url).with(eleve)).andExpect(jsonPath("$.attestation.statut").value("VALIDE"));
        String code=mapper.readTree(reponse.getContentAsString()).get("codeVerification").asText();
        try (var doc=org.apache.pdfbox.Loader.loadPDF(bytes)) {
            var image=new org.apache.pdfbox.rendering.PDFRenderer(doc).renderImageWithDPI(0,144);
            int w=image.getWidth(), h=image.getHeight();
            var lum=new com.google.zxing.RGBLuminanceSource(w,h,image.getRGB(0,0,w,h,null,0,w));
            var bitmap=new com.google.zxing.BinaryBitmap(new com.google.zxing.common.HybridBinarizer(lum));
            assertThat(new com.google.zxing.qrcode.QRCodeReader().decode(bitmap).getText())
                .endsWith("/api/attestations/verifications/"+code);
        }
        String publicUrl="/api/attestations/verifications/"+code;
        mvc.perform(get(publicUrl)).andExpect(jsonPath("$.statut").value("VALIDE"))
            .andExpect(jsonPath("$.apprenantId").doesNotExist());
        mvc.perform(patch(pdf.replace("/pdf","/statut")).with(admin).contentType("application/json")
            .content("{\"statut\":\"REVOQUEE\"}")).andExpect(status().isOk());
        mvc.perform(get(publicUrl)).andExpect(jsonPath("$.statut").value("REVOQUEE"));
        mvc.perform(get(pdf).with(eleve)).andExpect(status().isConflict());
        resultats.recevoir(evenement(url,21,20),"analyse.validee");
        mvc.perform(get(url+"/bilan").with(eleve)).andExpect(jsonPath("$.noteSur25").value(12.5));
    }

    @Test void echecEtFiltrage() throws Exception {
        var url=creer();
        changer(url,"{\"statut\":\"PASSAGE\"}");
        changer(url,"{\"statut\":\"EN_ANALYSE\",\"monologueId\":31,\"interactionId\":32}");
        resultats.recevoir(evenement(url,31,0).replace("EXAMEN","ENTRAINEMENT"),"analyse.echouee");
        mvc.perform(get(url+"/bilan").with(eleve)).andExpect(jsonPath("$.statut").value("EN_COURS"));
        resultats.recevoir(evenement(url,31,0),"analyse.echouee");
        mvc.perform(get(url+"/bilan").with(eleve)).andExpect(jsonPath("$.statut").value("ECHEC_ANALYSE"));
    }
}
