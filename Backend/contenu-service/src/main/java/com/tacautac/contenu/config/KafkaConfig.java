package com.tacautac.contenu.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableAsync;

/** Topics écrits par MS2. EnableAsync : SujetProducer envoie ses messages en arrière-plan. */
@Configuration
@EnableAsync
public class KafkaConfig {

    public static final String SUJET_CREE = "sujet.cree";
    public static final String SUJET_ARCHIVE = "sujet.archive";

    @Bean
    public NewTopic sujetCree() {
        return TopicBuilder.name(SUJET_CREE).build();
    }

    @Bean
    public NewTopic sujetArchive() {
        return TopicBuilder.name(SUJET_ARCHIVE).build();
    }
}
