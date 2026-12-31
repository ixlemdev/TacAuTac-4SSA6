package tn.esprit.tacautac.profil.kafka;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tn.esprit.tacautac.profil.dto.NiveauEstimeEvent;
import tn.esprit.tacautac.profil.service.IProfilService;

/** Idempotent. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NiveauEstimeConsumer {

    private final IProfilService profilService;

    @KafkaListener(topics = "${tacautac.kafka.topics.niveau-estime-maj}", groupId = "profil-service")
    public void onNiveauEstime(NiveauEstimeEvent evenement) {
        log.info("niveau.estime.maj reçu : apprenant {} {} -> {}", evenement.apprenantId(),
                evenement.ancienNiveau(), evenement.nouveauNiveau());
        if (evenement.apprenantId() == null || evenement.nouveauNiveau() == null) {
            throw new IllegalArgumentException("Événement niveau.estime.maj incomplet : " + evenement);
        }
        profilService.mettreAJourNiveau(evenement);
    }
}
