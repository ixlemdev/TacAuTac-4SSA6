package com.tacautac.examen;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(name="spring.kafka.listener.auto-startup",havingValue="true",matchIfMissing=true)
class Publication {
    private final Messages messages;
    private final KafkaTemplate<String,String> kafka;

    Publication(Messages messages, KafkaTemplate<String,String> kafka) {
        this.messages=messages;
        this.kafka=kafka;
    }

    @Scheduled(fixedDelay=5000)
    public void publier() {
        for (var m : messages.findTop20ByTopicOrderById(Resultats.FIN)) {
            try {
                kafka.send(m.topic,m.examenId.toString(),m.contenu).get(12,TimeUnit.SECONDS);
                messages.delete(m);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                org.slf4j.LoggerFactory.getLogger(Publication.class)
                    .warn("Publication différée pour l'examen {}",m.examenId);
                return;
            }
        }
    }
}
