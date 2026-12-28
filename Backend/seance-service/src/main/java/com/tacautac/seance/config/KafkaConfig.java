package com.tacautac.seance.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String AUDIO_RECU = "audio.recu";
    public static final String ENREGISTREMENT_SUPPRIME = "enregistrement.supprime";

    @Bean
    public NewTopic audioRecu() {
        return TopicBuilder.name(AUDIO_RECU).build();
    }

    @Bean
    public NewTopic enregistrementSupprime() {
        return TopicBuilder.name(ENREGISTREMENT_SUPPRIME).build();
    }
}