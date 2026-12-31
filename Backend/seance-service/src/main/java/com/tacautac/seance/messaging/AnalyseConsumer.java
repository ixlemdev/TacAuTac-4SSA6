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

    // note corrigee par le formateur
    @KafkaListener(topics = "analyse.validee", groupId = "seance-service")
    public void analyseValidee(AnalyseTermineeEvent evenement) {
        System.out.println("Message reçu de analyse.validee : " + evenement);
        enregistrementService.corrigerNote(evenement);
    }

    @KafkaListener(topics = "analyse.echouee", groupId = "seance-service")
    public void analyseEchouee(AnalyseEchoueeEvent evenement) {
        System.out.println("Message reçu de analyse.echouee : " + evenement);
        enregistrementService.noterEchec(evenement);
    }
}