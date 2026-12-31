package com.tacautac.contenu;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Un vrai broker Kafka est démarré en mémoire pour ces tests. */
@SpringBootTest(properties = {"spring.kafka.admin.auto-create=true",
        // 100 ms dans les autres tests : trop court pour le tout premier message
        "spring.kafka.producer.properties.max.block.ms=5000"})
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@EmbeddedKafka(partitions = 1, bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class SujetKafkaTests {

    private static final String SUJET = """
            {"titre":"%s","langue":"FR","niveau":"B2","typeTache":"DEBAT","certification":"DELF",
             "consigne":"Débattez.","tempsParoleSec":60}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private EmbeddedKafkaBroker broker;
    @Autowired
    private ObjectMapper json;

    @Test
    void creerPuisArchiverPublieUnMessageChacun() throws Exception {
        String corps = appeler(post("/api/sujets"), "f1", SUJET.formatted("Kafka"), 201);
        String id = json.readTree(corps).get("id").asText();
        // refusé, donc aucun message
        appeler(post("/api/sujets"), "f1", SUJET.formatted(" "), 400);
        appeler(delete("/api/sujets/" + id), "f2", null, 403);
        // le deuxième archivage ne change rien, donc aucun message
        appeler(delete("/api/sujets/" + id), "f1", null, 204);
        appeler(delete("/api/sujets/" + id), "f1", null, 204);
        // sert de repère : les messages sont envoyés dans l'ordre
        String repere = json.readTree(appeler(post("/api/sujets"), "f1", SUJET.formatted("Repère"), 201))
                .get("id").asText();
        appeler(delete("/api/sujets/" + repere), "f1", null, 204);

        List<ConsumerRecord<String, String>> crees = lire("sujet.cree", 2);
        assertThat(crees).extracting(ConsumerRecord::key).containsExactly(id, repere);
        assertThat(crees.get(0).headers()).isEmpty();
        JsonNode message = json.readTree(crees.get(0).value());
        assertThat(message).isEqualTo(json.readTree("""
                {"sujetId":%s,"titre":"Kafka","langue":"FR","niveau":"B2","typeTache":"DEBAT",
                 "certification":"DELF","formateurId":"f1"}""".formatted(id)));

        List<ConsumerRecord<String, String>> archives = lire("sujet.archive", 2);
        assertThat(archives).extracting(ConsumerRecord::key).containsExactly(id, repere);
        assertThat(json.readTree(archives.get(0).value())).isEqualTo(json.readTree("""
                {"sujetId":%s,"titre":"Kafka","formateurId":"f1"}""".formatted(id)));
    }

    private String appeler(MockHttpServletRequestBuilder requete, String id, String corps, int attendu)
            throws Exception {
        requete.header("X-Utilisateur-Id", id).header("X-Utilisateur-Roles", "FORMATEUR");
        if (corps != null) {
            requete.contentType(MediaType.APPLICATION_JSON).content(corps);
        }
        return mvc.perform(requete).andExpect(status().is(attendu)).andReturn().getResponse().getContentAsString();
    }

    private List<ConsumerRecord<String, String>> lire(String topic, int nombre) {
        Map<String, Object> reglages = KafkaTestUtils.consumerProps("lecteur-" + topic, "false", broker);
        reglages.put("auto.offset.reset", "earliest");
        List<ConsumerRecord<String, String>> messages = new ArrayList<>();
        try (Consumer<String, String> lecteur = new DefaultKafkaConsumerFactory<>(reglages,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            lecteur.subscribe(List.of(topic));
            KafkaTestUtils.getRecords(lecteur, Duration.ofSeconds(20), nombre).forEach(messages::add);
        }
        return messages;
    }
}
