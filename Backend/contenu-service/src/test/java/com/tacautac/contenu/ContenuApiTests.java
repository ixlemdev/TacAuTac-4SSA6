package com.tacautac.contenu;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** API complète sur une base H2 en mémoire, avec les 4 sujets de départ. Utilisateur donné par les en-têtes de test. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class ContenuApiTests {

    private static final String SUJET = """
            {"titre":"%s","langue":"FR","niveau":"%s","typeTache":"JEU_DE_ROLE","certification":"%s",
             "consigne":"Convainquez votre ami.","tempsPreparationSec":120,"tempsParoleSec":60,
             "relances":[{"texte":"Pourquoi ?"},{"texte":"Et ensuite ?"}]}""";

    @Autowired
    private MockMvc mvc;

    // ---------- sujets

    @Test
    void cycleDeVieDUnSujet() throws Exception {
        long id = creer("/api/sujets", SUJET.formatted("Cycle", "C2", "DALF"));
        String url = "/api/sujets/" + id;

        mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$.formateurId", is("f1")))
                .andExpect(jsonPath("$.actif", is(true)))
                .andExpect(jsonPath("$.relances[*].texte", is(java.util.List.of("Pourquoi ?", "Et ensuite ?"))));

        envoyer(put(url), "f1", "FORMATEUR", """
                {"titre":"Modifié","langue":"EN","niveau":"C2","typeTache":"DEBAT","consigne":"Discuss.",
                 "tempsParoleSec":45,"relances":[{"texte":"Why?"}]}""").andExpect(status().isOk());
        mvc.perform(get(url))
                .andExpect(jsonPath("$.titre", is("Modifié")))
                .andExpect(jsonPath("$.certification").isEmpty())
                .andExpect(jsonPath("$.relances", hasSize(1)))
                .andExpect(jsonPath("$.relances[0].texte", is("Why?")));

        lire("/api/sujets?niveau=C2&langue=EN").andExpect(jsonPath("$.content[*].id", hasItem((int) id)));
        envoyer(delete(url), "f1", "FORMATEUR", null).andExpect(status().isNoContent());
        lire("/api/sujets?niveau=C2&langue=EN").andExpect(jsonPath("$.content[*].id", not(hasItem((int) id))));
        lire("/api/sujets/tirage?langue=EN&niveau=C2").andExpect(status().isNotFound());
        // archivé, mais toujours lisible par son identifiant
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$.actif", is(false)));
    }

    @Test
    void laCreationRenvoieSonAdresseEtIgnoreLAuteurDuCorps() throws Exception {
        String corps = SUJET.formatted("Adresse", "B1", "DELF").replaceFirst("\\{", "{\"formateurId\":\"pirate\",");
        String reponse = envoyer(post("/api/sujets"), "f1", "FORMATEUR", corps)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.formateurId", is("f1")))
                .andReturn().getResponse().getHeader("Location");
        lire(reponse).andExpect(status().isOk()).andExpect(jsonPath("$.titre", is("Adresse")));
    }

    @Test
    void laRechercheCombineLesFiltresEtPagine() throws Exception {
        lire("/api/sujets?langue=FR&niveau=B2&type=DEBAT&certification=DELF").andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].titre", is(java.util.List.of("Les réseaux sociaux"))));
        lire("/api/sujets?langue=FR&niveau=B2&size=1&page=1")
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.number", is(1)))
                .andExpect(jsonPath("$.page.totalElements", is(2)));
        // le sujet 3 est archivé
        lire("/api/sujets?size=100").andExpect(jsonPath("$.content[*].actif", everyItem(is(true))));
    }

    @Test
    void leTirageRespecteLesCriteres() throws Exception {
        for (int i = 0; i < 10; i++) {
            lire("/api/sujets/tirage?langue=EN&niveau=C1&certification=IELTS").andExpect(status().isOk())
                    .andExpect(jsonPath("$.id", is(4)))
                    .andExpect(jsonPath("$.relances", hasSize(1)));
        }
        lire("/api/sujets/tirage?langue=EN&niveau=C1&certification=TOEFL").andExpect(status().isNotFound());
    }

    /** Champs lus par SujetDto de seance-service et par Sujets de examen-service. */
    @Test
    void contratLuParSeanceEtExamen() throws Exception {
        mvc.perform(get("/api/sujets/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.titre", is("Le télétravail")))
                .andExpect(jsonPath("$.langue", is("FR")))
                .andExpect(jsonPath("$.niveau", is("B2")))
                .andExpect(jsonPath("$.consigne").isNotEmpty())
                .andExpect(jsonPath("$.tempsParoleSec", is(60)))
                .andExpect(jsonPath("$.actif", is(true)));
        mvc.perform(get("/api/sujets/3")).andExpect(jsonPath("$.actif", is(false)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/sujets?niveau=A1", "/api/sujets?langue=DE", "/api/sujets?type=CHANT", "/api/sujets?page=-1",
            "/api/sujets?size=0", "/api/sujets?size=101", "/api/sujets/abc",
            "/api/sujets/tirage?niveau=B2", "/api/sujets/tirage?langue=FR", "/api/sujets/tirage?langue=FR&niveau=Z9",
            "/api/parcours?niveauCible=A1", "/api/exercices/recommandes?critere=FLUIDITE",
            "/api/exercices/recommandes?critere=VITESSE&niveau=B2"})
    void unParametreInvalideDonne400(String url) throws Exception {
        lire(url).andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "titre                | \"Titre\"       | \"  \"",
            "langue               | \"FR\"          | null",
            "consigne             | \"Convainquez votre ami.\" | \"\"",
            "tempsParoleSec       | 60              | 9",
            "tempsParoleSec       | 60              | 61",
            "tempsPreparationSec  | 120             | 1801",
            "tempsPreparationSec  | 120             | -1"})
    void unChampInvalideEstNommeDansLErreur(String champ, String valide, String invalide) throws Exception {
        String corps = SUJET.formatted("Titre", "B2", "DELF")
                .replace("\"" + champ + "\":" + valide, "\"" + champ + "\":" + invalide);
        envoyer(post("/api/sujets"), "f1", "FORMATEUR", corps).andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.erreurs." + champ).exists());
    }

    @Test
    void unCorpsIllisibleDonne400() throws Exception {
        envoyer(post("/api/sujets"), "f1", "FORMATEUR", "{").andExpect(status().isBadRequest());
        envoyer(post("/api/sujets"), "f1", "FORMATEUR", SUJET.formatted("Titre", "A1", "DELF"))
                .andExpect(status().isBadRequest());
        envoyer(post("/api/sujets"), "f1", "FORMATEUR",
                SUJET.formatted("Titre", "B2", "DELF").replace("Pourquoi ?", " ")).andExpect(status().isBadRequest());
    }

    // ---------- parcours, modules, exercices

    @Test
    void unParcoursSeConstruitEtSeRelitDansLOrdre() throws Exception {
        long parcours = creer("/api/parcours", """
                {"titre":"Vers le B2","langue":"FR","niveauCible":"B2"}""");
        long deux = creer("/api/parcours/" + parcours + "/modules", "{\"titre\":\"Débattre\",\"ordre\":2}");
        long un = creer("/api/parcours/" + parcours + "/modules", "{\"titre\":\"Présenter\",\"ordre\":1}");
        creer("/api/parcours/" + parcours + "/modules", "{\"titre\":\"Réviser\"}");
        creer("/api/modules/" + un + "/exercices", """
                {"titre":"Exposer","sujetId":1,"critereCible":"COHERENCE"}""");
        envoyer(post("/api/modules/" + deux + "/exercices"), "f1", "FORMATEUR", """
                {"titre":"Argumenter","sujetId":2,"critereCible":"LEXIQUE"}""")
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/exercices/")));

        lire("/api/parcours/" + parcours).andExpect(status().isOk())
                .andExpect(jsonPath("$.formateurId", is("f1")))
                .andExpect(jsonPath("$.modules[*].titre",
                        is(java.util.List.of("Présenter", "Débattre", "Réviser"))))
                .andExpect(jsonPath("$.modules[2].ordre", is(3)))
                .andExpect(jsonPath("$.modules[0].exercices[0].sujet.titre", is("Le télétravail")));
        lire("/api/parcours?langue=FR&niveauCible=B2").andExpect(jsonPath("$[*].id", hasItem((int) parcours)));
        lire("/api/parcours?langue=EN").andExpect(jsonPath("$[*].id", not(hasItem((int) parcours))));
    }

    @Test
    void modifierEtSupprimerParcoursModuleEtExercice() throws Exception {
        long p = creer("/api/parcours", "{\"titre\":\"P\",\"langue\":\"FR\",\"niveauCible\":\"B1\"}");
        long m = creer("/api/parcours/" + p + "/modules", "{\"titre\":\"M\",\"ordre\":4}");
        long e = creer("/api/modules/" + m + "/exercices", "{\"titre\":\"E\",\"sujetId\":1}");
        long autre = creer("/api/modules/" + m + "/exercices", "{\"titre\":\"F\",\"sujetId\":2}");
        String parcours = "/api/parcours/" + p;
        String module = "/api/modules/" + m;
        String exercice = "/api/exercices/" + e;
        String corpsParcours = "{\"titre\":\"P2\",\"langue\":\"EN\",\"niveauCible\":\"C1\"}";
        String corpsExercice = "{\"titre\":\"E2\",\"sujetId\":2,\"critereCible\":\"LEXIQUE\"}";

        // ni un autre formateur ni un apprenant
        for (String role : java.util.List.of("FORMATEUR", "APPRENANT")) {
            envoyer(put(parcours), "f2", role, corpsParcours).andExpect(status().isForbidden());
            envoyer(put(module), "f2", role, "{\"titre\":\"M2\"}").andExpect(status().isForbidden());
            envoyer(put(exercice), "f2", role, corpsExercice).andExpect(status().isForbidden());
            for (String url : java.util.List.of(parcours, module, exercice)) {
                envoyer(delete(url), "f2", role, null).andExpect(status().isForbidden());
            }
        }

        envoyer(put(parcours), "f1", "FORMATEUR", corpsParcours).andExpect(status().isOk());
        envoyer(put(module), "a1", "ADMIN", "{\"titre\":\"M2\"}").andExpect(status().isOk());
        envoyer(put(exercice), "f1", "FORMATEUR", corpsExercice).andExpect(status().isOk());
        lire(parcours).andExpect(jsonPath("$.titre", is("P2"))).andExpect(jsonPath("$.langue", is("EN")))
                .andExpect(jsonPath("$.formateurId", is("f1")));
        lire(module).andExpect(jsonPath("$.titre", is("M2"))).andExpect(jsonPath("$.ordre", is(4)))
                .andExpect(jsonPath("$.exercices", hasSize(2)));
        lire(exercice).andExpect(jsonPath("$.titre", is("E2"))).andExpect(jsonPath("$.sujet.id", is(2)))
                .andExpect(jsonPath("$.critereCible", is("LEXIQUE")));

        // le sujet 3 est archivé, le 9999 n'existe pas
        envoyer(put(exercice), "f1", "FORMATEUR", "{\"titre\":\"E\",\"sujetId\":3}").andExpect(status().isBadRequest());
        envoyer(put(exercice), "f1", "FORMATEUR", "{\"titre\":\"E\",\"sujetId\":9999}").andExpect(status().isNotFound());
        envoyer(put(module), "f1", "FORMATEUR", "{\"titre\":\"\"}").andExpect(status().isBadRequest());

        envoyer(delete(exercice), "f1", "FORMATEUR", null).andExpect(status().isNoContent());
        lire(exercice).andExpect(status().isNotFound());
        lire(module).andExpect(jsonPath("$.exercices", hasSize(1)));
        // supprimer le parcours supprime le reste, mais pas les sujets
        envoyer(delete(parcours), "a1", "ADMIN", null).andExpect(status().isNoContent());
        for (String url : java.util.List.of(parcours, module, "/api/exercices/" + autre)) {
            lire(url).andExpect(status().isNotFound());
        }
        lire("/api/sujets/2").andExpect(status().isOk());
    }

    @Test
    void supprimerUnModuleGardeLeParcours() throws Exception {
        long p = creer("/api/parcours", "{\"titre\":\"P\",\"langue\":\"FR\",\"niveauCible\":\"B1\"}");
        long m = creer("/api/parcours/" + p + "/modules", "{\"titre\":\"M\"}");
        creer("/api/modules/" + m + "/exercices", "{\"titre\":\"E\",\"sujetId\":1}");
        envoyer(delete("/api/modules/" + m), "f1", "FORMATEUR", null).andExpect(status().isNoContent());
        lire("/api/parcours/" + p).andExpect(status().isOk()).andExpect(jsonPath("$.modules", hasSize(0)));
    }

    @Test
    void lesRecommandationsSuiventLeCritereLeNiveauEtLArchivage() throws Exception {
        long sujet = creer("/api/sujets", SUJET.formatted("Intonation", "B1", "DELF"));
        long parcours = creer("/api/parcours", """
                {"titre":"Intonation","langue":"FR","niveauCible":"B1"}""");
        long module = creer("/api/parcours/" + parcours + "/modules", "{\"titre\":\"M\"}");
        creer("/api/modules/" + module + "/exercices",
                "{\"titre\":\"Ton\",\"critereCible\":\"INTONATION\",\"sujetId\":" + sujet + "}");
        creer("/api/modules/" + module + "/exercices",
                "{\"titre\":\"Autre\",\"critereCible\":\"GRAMMAIRE\",\"sujetId\":" + sujet + "}");

        String url = "/api/exercices/recommandes?critere=INTONATION&niveau=";
        lire(url + "B1").andExpect(status().isOk()).andExpect(jsonPath("$[*].titre", containsInAnyOrder("Ton")));
        lire(url + "C1").andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        envoyer(delete("/api/sujets/" + sujet), "f1", "FORMATEUR", null).andExpect(status().isNoContent());
        lire(url + "B1").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unExerciceExigeUnSujetExistantEtActif() throws Exception {
        long parcours = creer("/api/parcours", "{\"titre\":\"P\",\"langue\":\"FR\",\"niveauCible\":\"B1\"}");
        String url = "/api/modules/" + creer("/api/parcours/" + parcours + "/modules", "{\"titre\":\"M\"}")
                + "/exercices";
        envoyer(post(url), "f1", "FORMATEUR", "{\"titre\":\"E\",\"sujetId\":9999}").andExpect(status().isNotFound());
        envoyer(post(url), "f1", "FORMATEUR", "{\"titre\":\"E\",\"sujetId\":3}").andExpect(status().isBadRequest());
        envoyer(post(url), "f1", "FORMATEUR", "{\"titre\":\"E\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs.sujetId").exists());
    }

    // ---------- droits et ressources absentes

    @Test
    void seulLAuteurModifieEtLAdminSeulementLesSujets() throws Exception {
        String corps = SUJET.formatted("Droits", "B1", "DELF");
        String sujet = "/api/sujets/" + creer("/api/sujets", corps);
        envoyer(put(sujet), "f2", "FORMATEUR", corps).andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        envoyer(delete(sujet), "f2", "FORMATEUR", null).andExpect(status().isForbidden());
        envoyer(put(sujet), "a1", "ADMIN", corps).andExpect(status().isOk())
                .andExpect(jsonPath("$.formateurId", is("f1")));

        long parcours = creer("/api/parcours", "{\"titre\":\"P\",\"langue\":\"FR\",\"niveauCible\":\"B1\"}");
        long module = creer("/api/parcours/" + parcours + "/modules", "{\"titre\":\"M\"}");
        envoyer(post("/api/parcours/" + parcours + "/modules"), "f2", "FORMATEUR", "{\"titre\":\"X\"}")
                .andExpect(status().isForbidden());
        envoyer(post("/api/modules/" + module + "/exercices"), "f2", "FORMATEUR", "{\"titre\":\"X\",\"sujetId\":1}")
                .andExpect(status().isForbidden());
    }

    @Test
    void uneRessourceAbsenteDonne404() throws Exception {
        lire("/api/sujets/9999").andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", is("Sujet introuvable : 9999")));
        lire("/api/parcours/9999").andExpect(status().isNotFound());
        envoyer(put("/api/sujets/9999"), "f1", "FORMATEUR", SUJET.formatted("T", "B1", "DELF"))
                .andExpect(status().isNotFound());
        envoyer(delete("/api/sujets/9999"), "f1", "FORMATEUR", null).andExpect(status().isNotFound());
        envoyer(post("/api/parcours/9999/modules"), "f1", "FORMATEUR", "{\"titre\":\"M\"}")
                .andExpect(status().isNotFound());
        envoyer(post("/api/modules/9999/exercices"), "f1", "FORMATEUR", "{\"titre\":\"E\",\"sujetId\":1}")
                .andExpect(status().isNotFound());
    }

    // ---------- outils

    private ResultActions lire(String url) throws Exception {
        return envoyer(get(url), "e1", "APPRENANT", null);
    }

    private long creer(String url, String corps) throws Exception {
        String reponse = envoyer(post(url), "f1", "FORMATEUR", corps).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(reponse, "$.id")).longValue();
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String id, String role, String corps)
            throws Exception {
        requete.header("X-Utilisateur-Id", id).header("X-Utilisateur-Roles", role);
        if (corps != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(corps);
        }
        return mvc.perform(requete);
    }
}
