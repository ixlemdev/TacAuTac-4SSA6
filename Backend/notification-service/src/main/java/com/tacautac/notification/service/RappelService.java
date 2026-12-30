package com.tacautac.notification.service;

import com.tacautac.notification.dto.RappelDto;
import com.tacautac.notification.dto.RappelRequest;
import com.tacautac.notification.entity.RappelEntrainement;
import com.tacautac.notification.entity.TypeNotification;
import com.tacautac.notification.repository.RappelRepository;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RappelService {

    private final RappelRepository rappels;
    private final NotificationService notificationService;

    public RappelService(RappelRepository rappels, NotificationService notificationService) {
        this.rappels = rappels;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public RappelDto consulter(String apprenantId) {
        return rappels.findByApprenantId(apprenantId).map(RappelDto::depuis)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun rappel programmé"));
    }

    @Transactional
    public RappelDto regler(String apprenantId, RappelRequest demande) {
        RappelEntrainement rappel = rappels.findByApprenantId(apprenantId)
                .orElseGet(() -> new RappelEntrainement(apprenantId));
        boolean actif = demande.actif() == null || demande.actif();
        rappel.regler(demande.jours(), demande.heure(), actif, LocalDateTime.now());
        return RappelDto.depuis(rappels.save(rappel));
    }

    @Transactional
    public void supprimer(String apprenantId) {
        rappels.delete(rappels.findByApprenantId(apprenantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun rappel programmé")));
    }

    /** L'apprenant vient de s'entraîner : pas de rappel aujourd'hui. */
    @Transactional
    public void noterActivite(String apprenantId) {
        rappels.findByApprenantId(apprenantId).ifPresent(rappel -> rappel.noterActivite(LocalDateTime.now()));
    }

    /** Appelée chaque minute par TachesPlanifiees. */
    @Transactional
    public void envoyerRappels(LocalDateTime maintenant) {
        for (RappelEntrainement rappel : rappels.findByActifTrue()) {
            if (rappel.doitPartir(maintenant)) {
                notificationService.creer(rappel.getApprenantId(), TypeNotification.RAPPEL_ENTRAINEMENT,
                        "C'est l'heure de t'entraîner", "Quelques minutes de pratique suffisent pour progresser.",
                        "/seances", "rappel", maintenant.toLocalDate());
                rappel.noterEnvoi(maintenant);
            }
        }
    }
}
