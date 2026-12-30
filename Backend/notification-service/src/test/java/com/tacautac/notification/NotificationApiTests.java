package com.tacautac.notification;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.tacautac.notification.entity.Notification;
import com.tacautac.notification.entity.TypeNotification;
import com.tacautac.notification.repository.NotificationRepository;
import com.tacautac.notification.service.NotificationService;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@ActiveProfiles("dev")
@AutoConfigureMockMvc
class NotificationApiTests {

    private static final String UTILISATEUR = "X-Utilisateur-Id";
    private static final String ROLES = "X-Utilisateur-Roles";
    private static final String LUE = "{\"lue\":true}";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private NotificationRepository notifications;
    @Autowired
    private NotificationService service;

    private Long id;

    @BeforeEach
    void preparer() {
        notifications.deleteAll();
        id = enregistrer("app-1", "e1");
        enregistrer("app-1", "e2");
        enregistrer("app-2", "e3");
    }

    @Test
    void chacunNeVoitQueSesNotificationsLesPlusRecentesDAbord() throws Exception {
        mvc.perform(get("/api/notifications").header(UTILISATEUR, "app-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].message").value("message e2"));
        mvc.perform(get("/api/notifications").header(UTILISATEUR, "app-1").param("page", "1"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void marquerLueMetAJourLeCompteurEtLeFiltre() throws Exception {
        mvc.perform(patch("/api/notifications/" + id).header(UTILISATEUR, "app-1")
                        .contentType(MediaType.APPLICATION_JSON).content(LUE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lue").value(true))
                .andExpect(jsonPath("$.dateLecture").isNotEmpty());
        mvc.perform(get("/api/notifications/compteur").header(UTILISATEUR, "app-1"))
                .andExpect(jsonPath("$.nonLues").value(1));
        mvc.perform(get("/api/notifications").header(UTILISATEUR, "app-1").param("lue", "false"))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void toutMarquerLuNeToucheQueLUtilisateur() throws Exception {
        mvc.perform(patch("/api/notifications").header(UTILISATEUR, "app-1")
                        .contentType(MediaType.APPLICATION_JSON).content(LUE))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications/compteur").header(UTILISATEUR, "app-1"))
                .andExpect(jsonPath("$.nonLues").value(0));
        mvc.perform(get("/api/notifications/compteur").header(UTILISATEUR, "app-2"))
                .andExpect(jsonPath("$.nonLues").value(1));
    }

    @Test
    void erreurs() throws Exception {
        mvc.perform(delete("/api/notifications/" + id).header(UTILISATEUR, "app-2"))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(delete("/api/notifications/999999").header(UTILISATEUR, "app-1")).andExpect(status().isNotFound());
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/notifications").header(UTILISATEUR, "app-1").param("page", "-1"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/notifications/" + id).header(UTILISATEUR, "app-1")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lue\":false}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void supprimer() throws Exception {
        mvc.perform(delete("/api/notifications/" + id).header(UTILISATEUR, "app-1")).andExpect(status().isNoContent());
        mvc.perform(delete("/api/notifications/" + id).header(UTILISATEUR, "app-1")).andExpect(status().isNotFound());
    }

    @Test
    void leFluxNEnvoieQueSesPropresNotifications() throws Exception {
        MvcResult flux = mvc.perform(get("/api/notifications/flux").header(UTILISATEUR, "app-1"))
                .andExpect(status().isOk()).andReturn();
        service.creer("app-1", TypeNotification.FEEDBACK_PRET, "Pour moi", "m", null, "test", "e10");
        service.creer("app-2", TypeNotification.FEEDBACK_PRET, "Pour un autre", "m", null, "test", "e11");

        mvc.perform(get("/api/notifications/compteur").header(UTILISATEUR, "app-1"))
                .andExpect(jsonPath("$.nonLues").value(3));
        String recu = flux.getResponse().getContentAsString();
        org.hamcrest.MatcherAssert.assertThat(recu, Matchers.allOf(Matchers.containsString("event:notification"),
                Matchers.containsString("Pour moi"), Matchers.not(Matchers.containsString("Pour un autre"))));
    }

    @Test
    void preferences() throws Exception {
        mvc.perform(get("/api/notifications/preferences").header(UTILISATEUR, "app-9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailActif").value(false))
                .andExpect(jsonPath("$.tempsReelActif").value(true));
        mvc.perform(put("/api/notifications/preferences").header(UTILISATEUR, "app-9")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"emailActif":true,"tempsReelActif":false,"typesDesactives":["NIVEAU_ATTEINT"]}"""))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notifications/preferences").header(UTILISATEUR, "app-9"))
                .andExpect(jsonPath("$.emailActif").value(true))
                .andExpect(jsonPath("$.typesDesactives[0]").value("NIVEAU_ATTEINT"));
        mvc.perform(put("/api/notifications/preferences").header(UTILISATEUR, "app-9")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rappel() throws Exception {
        mvc.perform(get("/api/notifications/rappel").header(UTILISATEUR, "app-9").header(ROLES, "APPRENANT"))
                .andExpect(status().isNotFound());
        mvc.perform(put("/api/notifications/rappel").header(UTILISATEUR, "app-9").header(ROLES, "APPRENANT")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jours\":[\"THURSDAY\",\"MONDAY\"],\"heure\":\"18:30\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/notifications/rappel").header(UTILISATEUR, "app-9").header(ROLES, "APPRENANT"))
                .andExpect(jsonPath("$.jours[0]").value("MONDAY"))
                .andExpect(jsonPath("$.actif").value(true));
        mvc.perform(put("/api/notifications/rappel").header(UTILISATEUR, "app-9").header(ROLES, "APPRENANT")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"jours\":[],\"heure\":\"18:30\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/notifications/rappel").header(UTILISATEUR, "app-9").header(ROLES, "APPRENANT"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notifications/rappel").header(UTILISATEUR, "app-9").header(ROLES, "APPRENANT"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/notifications/rappel").header(UTILISATEUR, "form-1").header(ROLES, "FORMATEUR"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unAdminEnvoieUnMessageQueLeDestinataireConsulte() throws Exception {
        String corps = "{\"destinataireId\":\"app-1\",\"titre\":\"Maintenance\",\"message\":\"Ce soir\"}";
        String url = envoyer("ADMIN", corps).andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("MESSAGE_ADMIN"))
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get(url).header(UTILISATEUR, "app-1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.titre").value("Maintenance"));
        mvc.perform(get(url).header(UTILISATEUR, "app-2")).andExpect(status().isForbidden());
        mvc.perform(get("/api/notifications/999999").header(UTILISATEUR, "app-1")).andExpect(status().isNotFound());

        envoyer("APPRENANT", corps).andExpect(status().isForbidden());
        envoyer("ADMIN", "{\"destinataireId\":\"app-1\"}").andExpect(status().isBadRequest());
        envoyer("ADMIN", corps.replace("}", ",\"lien\":\"https://ailleurs.test\"}")).andExpect(status().isBadRequest());

        mvc.perform(put("/api/notifications/preferences").header(UTILISATEUR, "app-8")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"emailActif\":false,\"tempsReelActif\":true,\"typesDesactives\":[\"MESSAGE_ADMIN\"]}"));
        envoyer("ADMIN", corps.replace("app-1", "app-8")).andExpect(status().isConflict());
    }

    private ResultActions envoyer(String role, String corps) throws Exception {
        return mvc.perform(post("/api/notifications").header(UTILISATEUR, "admin-1").header(ROLES, role)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private Long enregistrer(String destinataire, String evenement) {
        return notifications.save(new Notification(destinataire, TypeNotification.FEEDBACK_PRET, "titre",
                "message " + evenement, null, "test:" + evenement)).getId();
    }
}
