package com.tacautac.notification.config;

import com.tacautac.notification.service.EmailService;
import com.tacautac.notification.service.RappelService;
import java.time.LocalDateTime;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Désactivées dans les tests, qui appellent directement les services. */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "tacautac.taches.actives", matchIfMissing = true)
public class TachesPlanifiees {

    private final EmailService emailService;
    private final RappelService rappelService;

    public TachesPlanifiees(EmailService emailService, RappelService rappelService) {
        this.emailService = emailService;
        this.rappelService = rappelService;
    }

    @Scheduled(fixedDelayString = "${tacautac.taches.delai-email:30s}")
    public void envoyerLesEmails() {
        emailService.envoyerEnAttente();
    }

    @Scheduled(cron = "0 * * * * *")
    public void envoyerLesRappels() {
        rappelService.envoyerRappels(LocalDateTime.now());
    }
}
