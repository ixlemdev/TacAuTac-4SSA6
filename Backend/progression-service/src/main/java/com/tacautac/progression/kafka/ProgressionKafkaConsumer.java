package com.tacautac.progression.kafka;

import com.tacautac.progression.dto.AnalyseResultatEvent;
import com.tacautac.progression.dto.AnalyseValideeEvent;
import com.tacautac.progression.dto.EnregistrementSupprimeEvent;
import com.tacautac.progression.dto.ExamenTermineEvent;
import com.tacautac.progression.service.ProgressionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consommateurs Kafka de MS5 (4 topics entrants selon Presentation_TacAuTac.pptx.pdf).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ProgressionKafkaConsumer {

    private final ProgressionService progressionService;

    @KafkaListener(
            topics = "${kafka.topics.analyse-terminee:analyse.terminee}",
            groupId = "${spring.kafka.consumer.group-id:progression-groupe}"
    )
    public void onAnalyseTerminee(AnalyseResultatEvent event) {
        log.info("[Kafka] analyse.terminee reçu : analyseId={}", event.getAnalyseId());
        progressionService.enregistrerAnalyse(event);
    }

    @KafkaListener(
            topics = "${kafka.topics.analyse-validee:analyse.validee}",
            groupId = "${spring.kafka.consumer.group-id:progression-groupe}"
    )
    public void onAnalyseValidee(AnalyseValideeEvent event) {
        log.info("[Kafka] analyse.validee reçu : analyseId={}", event.getAnalyseId());
        progressionService.validerAnalyse(event);
    }

    @KafkaListener(
            topics = "${kafka.topics.examen-termine:examen.termine}",
            groupId = "${spring.kafka.consumer.group-id:progression-groupe}"
    )
    public void onExamenTermine(ExamenTermineEvent event) {
        log.info("[Kafka] examen.termine reçu : examenId={}", event.getExamenId());
        progressionService.traiterExamenTermine(event);
    }

    @KafkaListener(
            topics = "${kafka.topics.enregistrement-supprime:enregistrement.supprime}",
            groupId = "${spring.kafka.consumer.group-id:progression-groupe}"
    )
    public void onEnregistrementSupprime(EnregistrementSupprimeEvent event) {
        log.info("[Kafka] enregistrement.supprime reçu : analyseId={}", event.getAnalyseId());
        progressionService.supprimerAnalyse(event);
    }
}
