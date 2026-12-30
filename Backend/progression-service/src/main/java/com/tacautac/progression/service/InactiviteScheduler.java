package com.tacautac.progression.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tâche planifiée quotidienne (US8) : détecte les apprenants inactifs
 * depuis 14 jours ou plus et génère les alertes INACTIVITE (publiées sur alerte.creee).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InactiviteScheduler {

    private final ProgressionService progressionService;

    @Scheduled(cron = "${progression.inactivite.cron:0 0 8 * * *}")
    public void verifierInactiviteApprenants() {
        int creees = progressionService.detecterAlertesInactivite();
        if (creees > 0) {
            log.info("[Scheduler] {} alerte(s) d'inactivité créée(s).", creees);
        } else {
            log.debug("[Scheduler] Aucune nouvelle inactivité détectée.");
        }
    }
}
