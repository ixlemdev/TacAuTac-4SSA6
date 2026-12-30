package tn.esprit.tacautac.profil.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Scénario complet sur les 12 endpoints, avec des JWT Keycloak simulés. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ProfilApiTest {

    @Autowired MockMvc mvc;

    /** Simule un JWT Keycloak (sub, nom, prénom, e-mail, realm_access.roles). */
    private MockHttpServletRequestBuilder en(MockHttpServletRequestBuilder req, String id, String roles) {
        List<String> listeRoles = Arrays.asList(roles.split(","));
        return req.with(jwt()
                        .jwt(j -> j.subject(id)
                                .claim("family_name", "Nom " + id)
                                .claim("given_name", "Prenom " + id)
                                .claim("email", id + "@tacautac.tn")
                                .claim("realm_access", Map.of("roles", listeRoles)))
                        .authorities(listeRoles.stream().<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList()))
                .contentType(MediaType.APPLICATION_JSON);
    }

    private void creerProfil(String id, String role) throws Exception {
        mvc.perform(en(post("/api/profils"), id, role)
                        .content("{\"langueCible\":\"EN\",\"niveauCible\":\"B2\",\"certificationVisee\":\"IELTS\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void profilEtConsentement() throws Exception {
        creerProfil("a1", "APPRENANT");

        mvc.perform(en(post("/api/profils"), "a1", "APPRENANT")
                        .content("{\"langueCible\":\"EN\",\"niveauCible\":\"B2\"}"))
                .andExpect(status().isConflict());

        mvc.perform(en(get("/api/profils/me"), "a1", "APPRENANT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("APPRENANT"))
                .andExpect(jsonPath("$.email").value("a1@tacautac.tn"))
                .andExpect(jsonPath("$.consentementVocal").value(false));

        mvc.perform(en(patch("/api/profils/a1/consentement"), "a1", "APPRENANT")
                        .content("{\"consentementVocal\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.consentementVocal").value(true))
                .andExpect(jsonPath("$.dateConsentement").exists());

        mvc.perform(en(put("/api/profils/a1"), "a1", "APPRENANT")
                        .content("{\"langueCible\":\"FR\",\"niveauCible\":\"C1\",\"certificationVisee\":\"DALF C1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.niveauCible").value("C1"));

        // un autre apprenant ne peut ni lire ni modifier
        mvc.perform(en(get("/api/profils/a1"), "a2", "APPRENANT")).andExpect(status().isForbidden());
        mvc.perform(en(patch("/api/profils/a1/consentement"), "a2", "APPRENANT")
                .content("{\"consentementVocal\":false}")).andExpect(status().isForbidden());

        // un service peut lire
        mvc.perform(en(get("/api/profils/a1"), "ms3", "SERVICE")).andExpect(status().isOk());

        mvc.perform(en(get("/api/profils/inconnu"), "adm", "ADMIN")).andExpect(status().isNotFound());
        mvc.perform(post("/api/profils").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"langueCible\":\"EN\",\"niveauCible\":\"B2\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(en(post("/api/profils"), "a3", "APPRENANT").content("{\"langueCible\":\"DE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void etablissementsEtGroupes() throws Exception {
        creerProfil("adm", "ADMIN");
        creerProfil("f1", "FORMATEUR");
        creerProfil("f2", "FORMATEUR");
        creerProfil("a1", "APPRENANT");

        // sans jeton : 401 ; un apprenant lit ses propres groupes ("Mes groupes"), pas ceux d'un autre : 403
        mvc.perform(get("/api/groupes?membreId=a1")).andExpect(status().isUnauthorized());
        mvc.perform(en(get("/api/groupes?membreId=a1"), "a1", "APPRENANT")).andExpect(status().isOk());
        mvc.perform(en(get("/api/groupes?membreId=a1"), "a2", "APPRENANT")).andExpect(status().isForbidden());

        mvc.perform(en(post("/api/etablissements"), "f1", "FORMATEUR")
                .content("{\"nom\":\"ESPRIT\",\"ville\":\"Tunis\"}")).andExpect(status().isForbidden());
        mvc.perform(en(post("/api/etablissements"), "adm", "ADMIN")
                        .content("{\"nom\":\"ESPRIT\",\"ville\":\"Tunis\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        String groupe = "{\"nom\":\"Anglais B2\",\"langue\":\"EN\",\"niveau\":\"B2\",\"formateurId\":\"%s\",\"etablissementId\":1}";
        mvc.perform(en(post("/api/groupes"), "adm", "ADMIN").content(groupe.formatted("a1")))
                .andExpect(status().isBadRequest());
        mvc.perform(en(post("/api/groupes"), "adm", "ADMIN").content(groupe.formatted("f1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.formateurId").value("f1"));

        mvc.perform(en(get("/api/etablissements/1/groupes"), "f1", "FORMATEUR"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));

        // listes pour choisir un formateur, un apprenant ou un établissement
        mvc.perform(en(get("/api/etablissements"), "adm", "ADMIN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].nom").value("ESPRIT"));
        mvc.perform(en(get("/api/profils?role=FORMATEUR"), "adm", "ADMIN"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(en(get("/api/profils"), "a1", "APPRENANT")).andExpect(status().isForbidden());

        // un autre formateur ne gère pas ce groupe
        mvc.perform(en(post("/api/groupes/1/membres"), "f2", "FORMATEUR").content("{\"profilId\":\"a1\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(en(post("/api/groupes/1/membres"), "f1", "FORMATEUR").content("{\"profilId\":\"f2\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(en(post("/api/groupes/1/membres"), "f1", "FORMATEUR").content("{\"profilId\":\"a1\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.nombreMembres").value(1));
        mvc.perform(en(post("/api/groupes/1/membres"), "f1", "FORMATEUR").content("{\"profilId\":\"a1\"}"))
                .andExpect(status().isConflict());

        mvc.perform(en(get("/api/groupes/1/membres"), "ms5", "SERVICE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value("a1"));
        mvc.perform(en(get("/api/groupes?formateurId=f1&membreId=a1"), "ms3", "SERVICE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(en(get("/api/groupes?formateurId=f2&membreId=a1"), "ms3", "SERVICE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(en(get("/api/groupes?membreId=a1"), "ms6", "SERVICE"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].formateurId").value("f1"));
        mvc.perform(en(get("/api/groupes"), "adm", "ADMIN")).andExpect(status().isBadRequest());

        mvc.perform(en(delete("/api/groupes/1/membres/a1"), "adm", "ADMIN")).andExpect(status().isNoContent());
        mvc.perform(en(delete("/api/groupes/1/membres/a1"), "adm", "ADMIN")).andExpect(status().isNotFound());
    }
}
