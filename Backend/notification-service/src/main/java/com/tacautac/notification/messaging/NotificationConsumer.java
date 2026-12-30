package com.tacautac.notification.messaging;

import com.tacautac.notification.client.ProfilClient;
import com.tacautac.notification.config.KafkaConfig;
import com.tacautac.notification.dto.AlerteCreeeEvent;
import com.tacautac.notification.dto.AnalyseEchoueeEvent;
import com.tacautac.notification.dto.AnalyseTermineeEvent;
import com.tacautac.notification.dto.AnalyseValideeEvent;
import com.tacautac.notification.dto.ExamenTermineEvent;
import com.tacautac.notification.dto.GroupeDto;
import com.tacautac.notification.dto.NiveauEstimeEvent;
import com.tacautac.notification.entity.TypeNotification;
import com.tacautac.notification.service.NotificationService;
import com.tacautac.notification.service.RappelService;
import java.util.Objects;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/** Écoute les faits annoncés par les autres services et crée la notification correspondante. */
@Component
public class NotificationConsumer {

    private final NotificationService notificationService;
    private final RappelService rappelService;
    private final ProfilClient profilClient;

    public NotificationConsumer(NotificationService notificationService, RappelService rappelService,
                                ProfilClient profilClient) {
        this.notificationService = notificationService;
        this.rappelService = rappelService;
        this.profilClient = profilClient;
    }

    @KafkaListener(topics = KafkaConfig.ANALYSE_TERMINEE, groupId = "notification-service")
    public void analyseTerminee(AnalyseTermineeEvent evenement) {
        System.out.println("Message reçu de analyse.terminee : " + evenement);
        rappelService.noterActivite(evenement.apprenantId());
        String score = evenement.scoreGlobal() == null ? "" : " Score global : " + evenement.scoreGlobal() + "/100.";
        notificationService.creer(evenement.apprenantId(), TypeNotification.FEEDBACK_PRET,
                "Ton feedback est prêt", "L'analyse de ta prise de parole est terminée." + score,
                "/analyses/" + evenement.analyseId(), KafkaConfig.ANALYSE_TERMINEE, evenement.analyseId());
    }

    @KafkaListener(topics = KafkaConfig.ANALYSE_ECHOUEE, groupId = "notification-service")
    public void analyseEchouee(AnalyseEchoueeEvent evenement) {
        System.out.println("Message reçu de analyse.echouee : " + evenement);
        notificationService.creer(evenement.apprenantId(), TypeNotification.ANALYSE_ECHOUEE,
                "Ton audio n'a pas pu être analysé", "Raison : " + evenement.raison() + ". Tu peux réessayer.",
                "/enregistrements/" + evenement.enregistrementId(), KafkaConfig.ANALYSE_ECHOUEE,
                evenement.enregistrementId());
    }

    @KafkaListener(topics = KafkaConfig.ANALYSE_VALIDEE, groupId = "notification-service")
    public void analyseValidee(AnalyseValideeEvent evenement) {
        System.out.println("Message reçu de analyse.validee : " + evenement);
        notificationService.creer(evenement.apprenantId(), TypeNotification.NOTE_VALIDEE,
                "Ta note est validée", "Ton formateur a validé la note de ta prise de parole.",
                "/analyses/" + evenement.analyseId(), KafkaConfig.ANALYSE_VALIDEE, evenement.analyseId());
    }

    @KafkaListener(topics = KafkaConfig.EXAMEN_TERMINE, groupId = "notification-service")
    public void examenTermine(ExamenTermineEvent evenement) {
        System.out.println("Message reçu de examen.termine : " + evenement);
        notificationService.creer(evenement.apprenantId(), TypeNotification.EPREUVE_TERMINEE,
                "Ton épreuve blanche est terminée", "Les résultats de ton épreuve sont disponibles.",
                "/examens/" + evenement.examenId(), KafkaConfig.EXAMEN_TERMINE, evenement.examenId());
    }

    // ce message n'a pas d'identifiant : sa position dans Kafka (partition-offset) en tient lieu
    @KafkaListener(topics = KafkaConfig.NIVEAU_ESTIME, groupId = "notification-service")
    public void niveauEstime(@Payload NiveauEstimeEvent evenement,
                             @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
                             @Header(KafkaHeaders.OFFSET) long offset) {
        System.out.println("Message reçu de niveau.estime.maj : " + evenement);
        if (!niveauMonte(evenement)) {
            System.out.println("Message ignoré : le niveau n'a pas monté");
            return;
        }
        notificationService.creer(evenement.apprenantId(), TypeNotification.NIVEAU_ATTEINT,
                "Niveau " + evenement.nouveauNiveau() + " atteint", "Bravo, ton niveau estimé passe à "
                        + evenement.nouveauNiveau() + ".",
                "/progression", KafkaConfig.NIVEAU_ESTIME, partition + "-" + offset);
    }

    // MS1 en panne : l'exception fait réessayer Kafka 3 fois, puis le message part dans alerte.creee.DLT
    @KafkaListener(topics = KafkaConfig.ALERTE_CREEE, groupId = "notification-service")
    public void alerteCreee(AlerteCreeeEvent evenement) {
        System.out.println("Message reçu de alerte.creee : " + evenement);
        profilClient.groupesDuMembre(evenement.apprenantId()).stream()
                .map(GroupeDto::formateurId)
                .filter(Objects::nonNull)
                .distinct()
                .forEach(formateurId -> notificationService.creer(formateurId, TypeNotification.ALERTE_APPRENANT,
                        "Un de tes apprenants a besoin de toi", evenement.message(),
                        "/progression/" + evenement.apprenantId(), KafkaConfig.ALERTE_CREEE, evenement.alerteId()));
    }

    // l'ordre alphabétique des niveaux CECRL (A1, A2, B1...) est aussi l'ordre de difficulté
    private static boolean niveauMonte(NiveauEstimeEvent evenement) {
        return evenement.nouveauNiveau() != null
                && (evenement.ancienNiveau() == null
                || evenement.nouveauNiveau().compareTo(evenement.ancienNiveau()) > 0);
    }
}
