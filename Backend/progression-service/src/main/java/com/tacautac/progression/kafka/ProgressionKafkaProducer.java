package com.tacautac.progression.kafka;

import com.tacautac.progression.dto.AlerteCreeeEvent;
import com.tacautac.progression.dto.NiveauEstimeMajEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * Producteur Kafka de MS5 :
 * - niveau.estime.maj → consommé par MS1 et MS6
 * - alerte.creee      → consommé par MS6 (notification-service)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProgressionKafkaProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topics.niveau-estime-maj:niveau.estime.maj}")
    private String topicNiveauEstimeMaj;

    @Value("${kafka.topics.alerte-creee:alerte.creee}")
    private String topicAlerteCreee;

    public void publierNiveauEstimeMaj(NiveauEstimeMajEvent event) {
        log.info("[Kafka] Publication {} pour apprenantId={} : {} -> {}",
                topicNiveauEstimeMaj, event.getApprenantId(),
                event.getAncienNiveau(), event.getNouveauNiveau());
        kafkaTemplate.send(topicNiveauEstimeMaj, event.getApprenantId(), event);
    }

    public void publierAlerteCreee(AlerteCreeeEvent event) {
        log.info("[Kafka] Publication {} : type={}, apprenantId={}",
                topicAlerteCreee, event.getType(), event.getApprenantId());
        kafkaTemplate.send(topicAlerteCreee, event.getApprenantId(), event);
    }
}
