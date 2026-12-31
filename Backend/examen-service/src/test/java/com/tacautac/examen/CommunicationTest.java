package com.tacautac.examen;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.*;
import org.springframework.security.oauth2.jwt.Jwt;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.Map;
import static org.assertj.core.api.Assertions.assertThat;
import static com.tacautac.examen.enums.NiveauCecrl.B2;
import static com.tacautac.examen.enums.StatutExamen.*;

@EmbeddedKafka(partitions=1, kraft=true, topics={"analyse.terminee","analyse.echouee","analyse.validee","examen.termine"})
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:communication","spring.jpa.hibernate.ddl-auto=create-drop",
    "eureka.client.enabled=false","spring.kafka.listener.auto-startup=true","examen.sujets-demo=2",
    "logging.level.org.apache.kafka=WARN","logging.level.kafka=WARN"})
class CommunicationTest {
    static HttpServer serveur;
    @DynamicPropertySource
    static void services(DynamicPropertyRegistry registry) throws IOException {
        serveur=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        reponse("/api/profils/adam","{\"certificationVisee\":\"DELF\",\"langueCible\":\"FR\"}");
        reponse("/api/sujets/2","{\"id\":2,\"langue\":\"FR\",\"niveau\":\"B2\",\"actif\":true}");
        serveur.start();
        for (String service : new String[]{"profil","contenu"})
            registry.add(service+".url",() -> "http://127.0.0.1:"+serveur.getAddress().getPort());
    }

    static void reponse(String chemin, String json) {
        serveur.createContext(chemin, req -> {
            byte[] corps=json.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            req.getResponseHeaders().set("Content-Type","application/json");
            req.sendResponseHeaders("Bearer test-ms4".equals(req.getRequestHeaders().getFirst("Authorization")) ? 200 : 403,corps.length);
            try(var flux=req.getResponseBody()) { flux.write(corps); }
        });
    }

    @AfterAll static void arreter() { if (serveur!=null) serveur.stop(0); }

    @Autowired EmbeddedKafkaBroker broker;
    @Autowired KafkaTemplate<String,String> kafka;
    @Autowired Examens examens;
    @Autowired ObjectMapper mapper;

    @Test void duProfilAuMessageFinal() throws Exception {
        var jwt=Jwt.withTokenValue("test-ms4").header("alg","test").subject("adam")
            .claim("realm_access",Map.of("roles",java.util.List.of("APPRENANT"))).build();
        var creation=examens.creer(jwt,new Examens.Demande(null,null,B2)).getBody();
        assertThat(creation.examen().getSujetId()).isEqualTo(2);
        Long id=creation.examen().getId();
        examens.transition(id,jwt,new Examens.Transition(PASSAGE,null,null));
        examens.transition(id,jwt,new Examens.Transition(EN_ANALYSE,41L,42L));
        var props=KafkaTestUtils.consumerProps("verification","false",broker);
        try (var lecteur=new KafkaConsumer<>(props,new StringDeserializer(),new StringDeserializer())) {
            broker.consumeFromAnEmbeddedTopic(lecteur,"examen.termine");
            for (int audio : new int[]{42,41}) {
                var event=Map.of("examenId",id,"apprenantId","adam","contexte","EXAMEN","enregistrementId",audio,
                    "analyseId","analyse-"+audio,"scoreGlobal",80);
                kafka.send("analyse.terminee","adam",mapper.writeValueAsString(event)).get();
            }
            var fin=KafkaTestUtils.getSingleRecord(lecteur,"examen.termine",Duration.ofSeconds(35));
            assertThat(mapper.readTree(fin.value()).get("noteEstimee").asDouble()).isEqualTo(20);
            assertThat(examens.bilan(id,jwt).statut()).isEqualTo("TERMINE");
        }
    }
}
