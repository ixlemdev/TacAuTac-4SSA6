package com.tacautac.notification.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJsonMessageConverter;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaConfig {

    public static final String ANALYSE_TERMINEE = "analyse.terminee";
    public static final String ANALYSE_ECHOUEE = "analyse.echouee";
    public static final String ANALYSE_VALIDEE = "analyse.validee";
    public static final String EXAMEN_TERMINE = "examen.termine";
    public static final String NIVEAU_ESTIME = "niveau.estime.maj";
    public static final String ALERTE_CREEE = "alerte.creee";

    // transforme le JSON reçu en objet Java, selon le paramètre du @KafkaListener
    @Bean
    public RecordMessageConverter convertisseurJson() {
        return new StringJsonMessageConverter();
    }

    // crée les topics s'ils n'existent pas encore
    @Bean
    public KafkaAdmin.NewTopics topics() {
        return new KafkaAdmin.NewTopics(topic(ANALYSE_TERMINEE), topic(ANALYSE_ECHOUEE), topic(ANALYSE_VALIDEE),
                topic(EXAMEN_TERMINE), topic(NIVEAU_ESTIME), topic(ALERTE_CREEE));
    }

    // un message en échec est réessayé 3 fois (1 s d'écart), puis rangé dans <topic>.DLT
    @Bean
    public DefaultErrorHandler gestionEchecs(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer versDlt = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (message, erreur) -> new TopicPartition(message.topic() + ".DLT", -1));
        return new DefaultErrorHandler(versDlt, new FixedBackOff(1000L, 3));
    }

    private static NewTopic topic(String nom) {
        return TopicBuilder.name(nom).build();
    }
}
