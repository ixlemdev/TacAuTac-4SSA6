package com.tacautac.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;

import com.tacautac.notification.client.ProfilClient;
import com.tacautac.notification.dto.GroupeDto;
import com.tacautac.notification.entity.Notification;
import com.tacautac.notification.entity.TypeNotification;
import com.tacautac.notification.exception.ServiceIndisponibleException;
import com.tacautac.notification.repository.NotificationRepository;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Un vrai broker Kafka est démarré en mémoire pour ces tests. */
@SpringBootTest(properties = {"spring.kafka.listener.auto-startup=true", "spring.kafka.admin.auto-create=true",
        "spring.datasource.url=jdbc:h2:mem:notification_kafka;MODE=MySQL;DB_CLOSE_DELAY=-1"})
@EmbeddedKafka(partitions = 1, topics = {"analyse.terminee.DLT", "alerte.creee.DLT"},
        bootstrapServersProperty = "spring.kafka.bootstrap-servers")
@DirtiesContext
class NotificationKafkaTests {

    @Autowired
    private KafkaTemplate<String, String> kafka;
    @Autowired
    private NotificationRepository notifications;
    @Autowired
    private EmbeddedKafkaBroker broker;
    @MockitoBean
    private ProfilClient profilClient;

    @BeforeEach
    void vider() {
        notifications.deleteAll();
    }

    @Test
    void analyseTermineeCreeUneNotification() {
        // le message exact envoyé par analyse-service, avec des clés que MS6 n'utilise pas
        kafka.send("analyse.terminee", "app-1", """
                {"analyseId":"an-1","enregistrementId":5,"apprenantId":"app-1","langue":"FR","niveau":"B1",
                 "contexte":"ENTRAINEMENT","examenId":null,"prononciation":80,"scoreGlobal":78.5,"niveauEstime":"B1"}
                """);

        Notification notification = attendreUne();
        assertThat(notification.getDestinataireId()).isEqualTo("app-1");
        assertThat(notification.getType()).isEqualTo(TypeNotification.FEEDBACK_PRET);
        assertThat(notification.getMessage()).contains("78.5");
        assertThat(notification.getEvenementSource()).isEqualTo("analyse.terminee:an-1");
        assertThat(notification.isLue()).isFalse();
    }

    @Test
    void memeMessageRecuDeuxFoisCreeUneSeuleNotification() {
        String message = "{\"analyseId\":\"an-2\",\"apprenantId\":\"app-1\",\"scoreGlobal\":60.0}";
        kafka.send("analyse.terminee", "app-1", message);
        kafka.send("analyse.terminee", "app-1", message);
        // même partition, donc lu après les deux premiers
        kafka.send("analyse.terminee", "app-1", "{\"analyseId\":\"an-3\",\"apprenantId\":\"app-1\"}");

        await().atMost(Duration.ofSeconds(20)).until(() ->
                notifications.existsByDestinataireIdAndEvenementSource("app-1", "analyse.terminee:an-3"));
        assertThat(notifications.count()).isEqualTo(2);
    }

    @Test
    void analyseEchoueeCreeUneNotification() {
        kafka.send("analyse.echouee", "app-1", """
                {"enregistrementId":5,"apprenantId":"app-1","contexte":"ENTRAINEMENT","examenId":null,
                 "raison":"audio inaudible"}
                """);

        Notification notification = attendreUne();
        assertThat(notification.getType()).isEqualTo(TypeNotification.ANALYSE_ECHOUEE);
        assertThat(notification.getMessage()).contains("audio inaudible");
    }

    @Test
    void noteValideeEtExamenTermineCreentChacunUneNotification() {
        kafka.send("analyse.validee", "app-1",
                "{\"analyseId\":\"an-4\",\"apprenantId\":\"app-1\",\"formateurId\":\"form-1\"}");
        kafka.send("examen.termine", "app-1",
                "{\"examenId\":7,\"apprenantId\":\"app-1\",\"noteEstimee\":14.5,\"niveauAtteint\":\"B2\"}");

        await().atMost(Duration.ofSeconds(20)).until(() -> notifications.count() == 2);
        assertThat(notifications.findAll()).extracting(Notification::getType)
                .containsExactlyInAnyOrder(TypeNotification.NOTE_VALIDEE, TypeNotification.EPREUVE_TERMINEE);
    }

    @Test
    void seulUnNiveauQuiMonteCreeUneNotification() {
        kafka.send("niveau.estime.maj", "app-1",
                "{\"apprenantId\":\"app-1\",\"langue\":\"FR\",\"ancienNiveau\":\"B2\",\"nouveauNiveau\":\"B1\"}");
        kafka.send("niveau.estime.maj", "app-1",
                "{\"apprenantId\":\"app-1\",\"langue\":\"FR\",\"ancienNiveau\":\"B1\",\"nouveauNiveau\":\"B2\"}");

        assertThat(attendreUne().getTitre()).isEqualTo("Niveau B2 atteint");
    }

    @Test
    void messageIllisibleOuIncompletPartDansLeTopicDlt() {
        kafka.send("analyse.terminee", "x", "ceci n'est pas du JSON");
        kafka.send("analyse.terminee", "x", "{\"analyseId\":\"an-5\"}");

        assertThat(lire("analyse.terminee.DLT", 2))
                .containsExactly("ceci n'est pas du JSON", "{\"analyseId\":\"an-5\"}");
        assertThat(notifications.count()).isZero();
    }

    @Test
    void uneAlerteEstEnvoyeeUneFoisAChaqueFormateur() {
        when(profilClient.groupesDuMembre("app-1")).thenReturn(List.of(
                new GroupeDto(1L, "form-1"), new GroupeDto(2L, "form-1"), new GroupeDto(3L, "form-2")));
        kafka.send("alerte.creee", "app-1", """
                {"alerteId":1,"apprenantId":"app-1","type":"INACTIVITE","message":"Aucune pratique depuis 7 jours"}
                """);

        await().atMost(Duration.ofSeconds(20)).until(() -> notifications.count() == 2);
        assertThat(notifications.findAll()).extracting(Notification::getDestinataireId)
                .containsExactlyInAnyOrder("form-1", "form-2");
    }

    @Test
    void alerteGardeeDansLeTopicDltSiProfilServiceEstEnPanne() {
        when(profilClient.groupesDuMembre("app-1"))
                .thenThrow(new ServiceIndisponibleException("profil-service", null));
        String message = "{\"alerteId\":2,\"apprenantId\":\"app-1\",\"message\":\"m\"}";
        kafka.send("alerte.creee", "app-1", message);

        assertThat(lire("alerte.creee.DLT", 1)).containsExactly(message);
        assertThat(notifications.count()).isZero();
    }

    private List<String> lire(String topic, int nombre) {
        Map<String, Object> reglages = KafkaTestUtils.consumerProps("lecteur-" + topic, "true", broker);
        reglages.put("auto.offset.reset", "earliest");
        try (Consumer<String, String> lecteur = new DefaultKafkaConsumerFactory<>(reglages,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(lecteur, topic);
            List<String> recus = new ArrayList<>();
            KafkaTestUtils.getRecords(lecteur, Duration.ofSeconds(30), nombre).forEach(r -> recus.add(r.value()));
            return recus;
        }
    }

    private Notification attendreUne() {
        await().atMost(Duration.ofSeconds(20)).until(() -> notifications.count() == 1);
        return notifications.findAll().get(0);
    }
}
