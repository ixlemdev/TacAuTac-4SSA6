package tn.esprit.tacautac.profil.kafka;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;
import tn.esprit.tacautac.profil.entity.Profil;
import tn.esprit.tacautac.profil.entity.RoleMetier;
import tn.esprit.tacautac.profil.repository.ProfilRepository;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Test avec un vrai broker Kafka embarqué (pas besoin de Kafka installé). */
@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.kafka.listener.auto-startup=true"
})
@EmbeddedKafka(partitions = 1, topics = {"niveau.estime.maj", "niveau.estime.maj.DLT"})
@DirtiesContext
class NiveauEstimeConsumerTest {

    @Autowired ProfilRepository profilRepository;
    @Autowired EmbeddedKafkaBroker broker;

    private KafkaTemplate<String, String> envoyeur() {
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                KafkaTestUtils.producerProps(broker),
                new org.apache.kafka.common.serialization.StringSerializer(),
                new org.apache.kafka.common.serialization.StringSerializer()));
    }

    @Test
    void niveauMisAJourPuisMessageIllisibleEnDlt() throws Exception {
        KafkaTemplate<String, String> envoyeur = envoyeur();
        profilRepository.save(Profil.builder().id("a1").role(RoleMetier.APPRENANT)
                .langueCible(Langue.EN).niveauCible(NiveauCecrl.C1).niveauActuel(NiveauCecrl.B1).build());

        envoyeur.send("niveau.estime.maj", "a1",
                "{\"apprenantId\":\"a1\",\"langue\":\"EN\",\"ancienNiveau\":\"B1\",\"nouveauNiveau\":\"B2\"}").get();

        await().atMost(Duration.ofSeconds(20)).untilAsserted(() ->
                assertThat(profilRepository.findById("a1").orElseThrow().getNiveauActuel())
                        .isEqualTo(NiveauCecrl.B2));

        // un message illisible ne bloque pas le consommateur : il part dans niveau.estime.maj.DLT
        envoyeur.send("niveau.estime.maj", "x", "ceci n'est pas du JSON").get();

        Map<String, Object> props = KafkaTestUtils.consumerProps("test-dlt", "true", broker);
        props.put("auto.offset.reset", "earliest");
        try (Consumer<String, String> dlt = new DefaultKafkaConsumerFactory<>(props,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(dlt, "niveau.estime.maj.DLT");
            ConsumerRecord<String, String> enEchec =
                    KafkaTestUtils.getSingleRecord(dlt, "niveau.estime.maj.DLT", Duration.ofSeconds(20));
            assertThat(enEchec.value()).isEqualTo("ceci n'est pas du JSON");
        }
    }
}
