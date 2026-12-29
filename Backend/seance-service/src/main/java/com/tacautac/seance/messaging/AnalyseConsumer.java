package com.tacautac.seance.messaging;

import com.tacautac.seance.dto.AnalyseTermineeEvent;
import com.tacautac.seance.service.EnregistrementService;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.tacautac.seance.dto.AnalyseEchoueeEvent;

@Component
public class AnalyseConsumer {

    private final EnregistrementService enregistrementService;

    public AnalyseConsumer(EnregistrementService enregistrementService) {
        this.enregistrementService = enregistrementService;
    }

    @KafkaListener(topics = "analyse.terminee", groupId = "seance-service")
    public void analyseTerminee(AnalyseTermineeEvent evenement) {
        System.out.println("Message reçu de analyse.terminee : " + evenement);
        enregistrementService.noterAnalyse(evenement);
    }

    @KafkaListener(topics = "analyse.echouee", groupId = "seance-service")
    public void analyseEchouee(AnalyseEchoueeEvent evenement) {
        System.out.println("Message reçu de analyse.echouee : " + evenement);
        enregistrementService.noterEchec(evenement);
    }
}