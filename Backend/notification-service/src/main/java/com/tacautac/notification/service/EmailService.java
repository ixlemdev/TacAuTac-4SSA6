package com.tacautac.notification.service;

import com.tacautac.notification.client.ProfilClient;
import com.tacautac.notification.dto.ProfilDto;
import com.tacautac.notification.entity.EnvoiEmail;
import com.tacautac.notification.entity.Notification;
import com.tacautac.notification.entity.StatutEnvoi;
import com.tacautac.notification.exception.RessourceIntrouvableException;
import com.tacautac.notification.exception.ServiceIndisponibleException;
import com.tacautac.notification.repository.EnvoiEmailRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final EnvoiEmailRepository envois;
    private final ProfilClient profilClient;
    private final JavaMailSender serveurMail;
    private final String expediteur;
    private final String adresseFrontend;

    public EmailService(EnvoiEmailRepository envois, ProfilClient profilClient, JavaMailSender serveurMail,
                        @Value("${tacautac.mail.expediteur}") String expediteur,
                        @Value("${tacautac.frontend-url}") String adresseFrontend) {
        this.envois = envois;
        this.profilClient = profilClient;
        this.serveurMail = serveurMail;
        this.expediteur = expediteur;
        this.adresseFrontend = adresseFrontend;
    }

    /** Appelée régulièrement par TachesPlanifiees. */
    public void envoyerEnAttente() {
        for (EnvoiEmail envoi : envois.findTop50ByStatutOrderByIdAsc(StatutEnvoi.EN_ATTENTE)) {
            envoyer(envoi);
            envois.save(envoi);
        }
    }

    private void envoyer(EnvoiEmail envoi) {
        Notification notification = envoi.getNotification();
        try {
            // l'adresse est demandée à MS1 à chaque envoi : MS6 n'en garde pas de copie
            ProfilDto profil = profilClient.trouverProfil(notification.getDestinataireId());
            if (profil == null || profil.email() == null || profil.email().isBlank()) {
                envoi.abandonner("Aucune adresse e-mail");
                return;
            }
            serveurMail.send(rediger(notification, profil));
            envoi.reussir();
        } catch (RessourceIntrouvableException e) {
            envoi.abandonner("Profil introuvable");
        } catch (ServiceIndisponibleException e) {
            envoi.reporter(e.getMessage());
        } catch (MailException e) {
            envoi.rater(e.getMessage());
        }
    }

    // ni score ni transcription : seulement le titre et un lien (données personnelles)
    private SimpleMailMessage rediger(Notification notification, ProfilDto profil) {
        String prenom = profil.prenom() == null ? "" : " " + profil.prenom();
        String lien = adresseFrontend + (notification.getLien() == null ? "" : notification.getLien());
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(expediteur);
        mail.setTo(profil.email());
        mail.setSubject("Tac au Tac : " + notification.getTitre());
        mail.setText("Bonjour" + prenom + ",\n\n" + notification.getTitre() + ".\n\nVoir dans l'application : " + lien);
        return mail;
    }
}
