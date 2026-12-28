package com.tacautac.seance.messaging;

import com.tacautac.seance.config.KafkaConfig;
import com.tacautac.seance.dto.AudioRecuEvent;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import com.tacautac.seance.dto.EnregistrementSupprimeEvent;

@Component
public class AudioProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public AudioProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    // appelee seulement quand l'enregistrement est vraiment sauvegarde en base
    @TransactionalEventListener
    public void envoyer(AudioRecuEvent evenement) {
        kafkaTemplate.send(KafkaConfig.AUDIO_RECU, evenement.apprenantId(), evenement);
        System.out.println("Message envoyé dans audio.recu : " + evenement);
    }

    @TransactionalEventListener
    public void envoyerSuppression(EnregistrementSupprimeEvent evenement) {
        kafkaTemplate.send(KafkaConfig.ENREGISTREMENT_SUPPRIME, evenement.apprenantId(), evenement);
        System.out.println("Message envoyé dans enregistrement.supprime : " + evenement);
    }
}