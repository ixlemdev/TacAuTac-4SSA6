package com.tacautac.contenu.messaging;

import com.tacautac.contenu.config.KafkaConfig;
import com.tacautac.contenu.dto.SujetArchiveEvent;
import com.tacautac.contenu.dto.SujetCreeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Prévient les autres services, seulement quand le sujet est vraiment sauvegardé en base.
 * Async : si Kafka est arrêté, le formateur n'attend pas ; le message est alors perdu et l'erreur journalisée.
 */
@Component
public class SujetProducer {

    private static final Logger LOG = LoggerFactory.getLogger(SujetProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public SujetProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @Async
    @TransactionalEventListener
    public void envoyerCreation(SujetCreeEvent evenement) {
        envoyer(KafkaConfig.SUJET_CREE, evenement.sujetId(), evenement);
    }

    @Async
    @TransactionalEventListener
    public void envoyerArchivage(SujetArchiveEvent evenement) {
        envoyer(KafkaConfig.SUJET_ARCHIVE, evenement.sujetId(), evenement);
    }

    private void envoyer(String topic, Long sujetId, Object evenement) {
        try {
            kafkaTemplate.send(topic, sujetId.toString(), evenement).join();
            LOG.info("Message envoyé dans {} : {}", topic, evenement);
        } catch (RuntimeException e) {
            LOG.error("Message non envoyé dans {} : {} ({})", topic, evenement, e.getMessage());
        }
    }
}
