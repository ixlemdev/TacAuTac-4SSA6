package com.tacautac.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tacautac.notification.client.ProfilClient;
import com.tacautac.notification.dto.PreferenceDto;
import com.tacautac.notification.dto.ProfilDto;
import com.tacautac.notification.dto.RappelRequest;
import com.tacautac.notification.entity.EnvoiEmail;
import com.tacautac.notification.entity.RappelEntrainement;
import com.tacautac.notification.entity.StatutEnvoi;
import com.tacautac.notification.entity.TypeNotification;
import com.tacautac.notification.exception.RessourceIntrouvableException;
import com.tacautac.notification.exception.ServiceIndisponibleException;
import com.tacautac.notification.repository.EnvoiEmailRepository;
import com.tacautac.notification.repository.NotificationRepository;
import com.tacautac.notification.service.EmailService;
import com.tacautac.notification.service.NotificationService;
import com.tacautac.notification.service.PreferenceService;
import com.tacautac.notification.service.RappelService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class EmailEtRappelTests {

    private static final LocalDate LUNDI = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));

    @Autowired
    private NotificationService notificationService;
    @Autowired
    private PreferenceService preferenceService;
    @Autowired
    private EmailService emailService;
    @Autowired
    private RappelService rappelService;
    @Autowired
    private NotificationRepository notifications;
    @Autowired
    private EnvoiEmailRepository envois;
    @MockitoBean
    private ProfilClient profilClient;
    @MockitoBean
    private JavaMailSender serveurMail;

    @BeforeEach
    void preparer() {
        envois.deleteAll();
        notifications.deleteAll();
        preferenceService.modifier("app-1", new PreferenceDto(true, true, Set.of(TypeNotification.NIVEAU_ATTEINT)));
        when(profilClient.trouverProfil("app-1")).thenReturn(new ProfilDto("app-1", "nada@tacautac.test", "Nada"));
    }

    @Test
    void lEmailContientLeTitreEtLeLienMaisPasLeDetail() {
        creer("app-1", TypeNotification.FEEDBACK_PRET);
        emailService.envoyerEnAttente();

        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(serveurMail).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly("nada@tacautac.test");
        assertThat(mail.getValue().getSubject()).contains("Ton feedback est prêt");
        assertThat(mail.getValue().getText()).contains("Nada", "http://localhost:4200/analyses/1")
                .doesNotContain("78.5");
        assertThat(seulEnvoi().getStatut()).isEqualTo(StatutEnvoi.ENVOYE);
    }

    @Test
    void lesPreferencesSontRespectees() {
        creer("app-1", TypeNotification.NIVEAU_ATTEINT);
        assertThat(notifications.count()).isZero();

        // app-2 n'a rien réglé : une notification, mais pas d'e-mail
        creer("app-2", TypeNotification.FEEDBACK_PRET);
        assertThat(notifications.count()).isEqualTo(1);
        assertThat(envois.count()).isZero();
    }

    @Test
    void abandonApresTroisEchecsDuServeurDeMail() {
        doThrow(new MailSendException("serveur arrêté")).when(serveurMail).send(any(SimpleMailMessage.class));
        creer("app-1", TypeNotification.FEEDBACK_PRET);
        emailService.envoyerEnAttente();
        assertThat(seulEnvoi().getStatut()).isEqualTo(StatutEnvoi.EN_ATTENTE);
        for (int i = 0; i < 3; i++) {
            emailService.envoyerEnAttente();
        }

        assertThat(seulEnvoi().getStatut()).isEqualTo(StatutEnvoi.ECHEC);
        verify(serveurMail, times(3)).send(any(SimpleMailMessage.class));
    }

    @Test
    void siProfilServiceEstEnPanneLEmailResteEnAttente() {
        when(profilClient.trouverProfil("app-1")).thenThrow(new ServiceIndisponibleException("profil-service", null));
        creer("app-1", TypeNotification.FEEDBACK_PRET);
        for (int i = 0; i < 4; i++) {
            emailService.envoyerEnAttente();
        }

        assertThat(seulEnvoi().getStatut()).isEqualTo(StatutEnvoi.EN_ATTENTE);
        assertThat(seulEnvoi().getTentatives()).isZero();
    }

    @Test
    void sansProfilLEmailEstAbandonne() {
        when(profilClient.trouverProfil("app-1")).thenThrow(new RessourceIntrouvableException("404"));
        creer("app-1", TypeNotification.FEEDBACK_PRET);
        emailService.envoyerEnAttente();

        assertThat(seulEnvoi().getStatut()).isEqualTo(StatutEnvoi.ECHEC);
        verify(serveurMail, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void supprimerUneNotificationSupprimeSonEmail() {
        creer("app-1", TypeNotification.FEEDBACK_PRET);
        notificationService.supprimer(notifications.findAll().get(0).getId(), "app-1");

        assertThat(notifications.count()).isZero();
        assertThat(envois.count()).isZero();
    }

    @Test
    void leRappelPartUneSeuleFoisParJour() {
        rappelService.regler("app-1", new RappelRequest(Set.of(DayOfWeek.MONDAY), LocalTime.of(18, 30), null));
        rappelService.envoyerRappels(LUNDI.atTime(18, 29));
        assertThat(notifications.count()).isZero();

        rappelService.envoyerRappels(LUNDI.atTime(18, 30));
        rappelService.envoyerRappels(LUNDI.atTime(18, 31));
        assertThat(notifications.count()).isEqualTo(1);

        rappelService.envoyerRappels(LUNDI.plusWeeks(1).atTime(18, 30));
        assertThat(notifications.count()).isEqualTo(2);
    }

    @Test
    void casOuLeRappelNePartPas() {
        LocalDateTime heure = LUNDI.atTime(18, 30);
        assertThat(rappel(true, LUNDI.atStartOfDay()).doitPartir(heure)).isTrue();

        assertThat(rappel(true, LUNDI.atStartOfDay()).doitPartir(heure.plusDays(1))).as("mauvais jour").isFalse();
        assertThat(rappel(false, LUNDI.atStartOfDay()).doitPartir(heure)).as("désactivé").isFalse();
        assertThat(rappel(true, LUNDI.atTime(19, 0)).doitPartir(LUNDI.atTime(19, 1))).as("réglé après").isFalse();
        RappelEntrainement dejaEntraine = rappel(true, LUNDI.atStartOfDay());
        dejaEntraine.noterActivite(LUNDI.atTime(10, 0));
        assertThat(dejaEntraine.doitPartir(heure)).as("déjà entraîné").isFalse();
    }

    private void creer(String destinataire, TypeNotification type) {
        notificationService.creer(destinataire, type, "Ton feedback est prêt", "Score global : 78.5/100.",
                "/analyses/1", "test", "e1");
    }

    private EnvoiEmail seulEnvoi() {
        assertThat(envois.count()).isEqualTo(1);
        return envois.findAll().get(0);
    }

    private static RappelEntrainement rappel(boolean actif, LocalDateTime reglage) {
        RappelEntrainement rappel = new RappelEntrainement("app-1");
        rappel.regler(Set.of(DayOfWeek.MONDAY), LocalTime.of(18, 30), actif, reglage);
        return rappel;
    }
}
