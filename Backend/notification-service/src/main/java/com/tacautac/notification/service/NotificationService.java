package com.tacautac.notification.service;

import com.tacautac.notification.dto.NotificationCreee;
import com.tacautac.notification.dto.NotificationDto;
import com.tacautac.notification.dto.NotificationRequest;
import com.tacautac.notification.entity.EnvoiEmail;
import com.tacautac.notification.entity.Notification;
import com.tacautac.notification.entity.PreferenceNotification;
import com.tacautac.notification.entity.TypeNotification;
import com.tacautac.notification.repository.EnvoiEmailRepository;
import com.tacautac.notification.repository.NotificationRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationService {

    private static final int TAILLE_PAGE = 20;

    private final NotificationRepository notifications;
    private final EnvoiEmailRepository envois;
    private final PreferenceService preferenceService;
    private final ApplicationEventPublisher evenements;

    public NotificationService(NotificationRepository notifications, EnvoiEmailRepository envois,
                               PreferenceService preferenceService, ApplicationEventPublisher evenements) {
        this.notifications = notifications;
        this.envois = envois;
        this.preferenceService = preferenceService;
        this.evenements = evenements;
    }

    /**
     * Crée une seule notification par événement, même si Kafka livre le message deux fois.
     * Vide si le message est ignoré (doublon ou type désactivé).
     */
    @Transactional
    public Optional<NotificationDto> creer(String destinataireId, TypeNotification type, String titre, String message, String lien,
                      String topic, Object idEvenement) {
        // message incomplet : l'exception l'envoie dans le topic .DLT au lieu de le perdre
        if (destinataireId == null || destinataireId.isBlank() || idEvenement == null) {
            throw new IllegalArgumentException("Message sans destinataire ou sans identifiant dans " + topic);
        }

        String source = topic + ":" + idEvenement;
        if (notifications.existsByDestinataireIdAndEvenementSource(destinataireId, source)) {
            System.out.println("Message ignoré : notification déjà créée pour " + source);
            return Optional.empty();
        }

        PreferenceNotification preference = preferenceService.trouver(destinataireId);
        if (!preference.accepte(type)) {
            System.out.println("Message ignoré : l'utilisateur a désactivé " + type);
            return Optional.empty();
        }

        Notification notification = notifications.save(
                new Notification(destinataireId, type, titre, message, lien, source));
        System.out.println("===========================");
        System.out.println("    NOUVELLE NOTIFICATION");
        System.out.println("===========================");
        System.out.println(type + " : " + titre + " - " + message);
        System.out.println("===========================");

        // l'e-mail est enregistré dans la même transaction, puis envoyé par une tâche planifiée
        if (preference.isEmailActif()) {
            envois.save(new EnvoiEmail(notification));
        }
        NotificationDto dto = NotificationDto.depuis(notification);
        if (preference.isTempsReelActif()) {
            evenements.publishEvent(new NotificationCreee(destinataireId, dto));
        }
        return Optional.of(dto);
    }

    /** Message d'un administrateur : chaque envoi est nouveau, d'où l'identifiant aléatoire. */
    @Transactional
    public NotificationDto envoyerMessage(NotificationRequest demande) {
        return creer(demande.destinataireId(), TypeNotification.MESSAGE_ADMIN, demande.titre(), demande.message(),
                demande.lien(), "admin", UUID.randomUUID())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
                        "L'utilisateur a désactivé ce type de notification"));
    }

    @Transactional(readOnly = true)
    public NotificationDto consulter(Long id, String utilisateurId) {
        return NotificationDto.depuis(trouver(id, utilisateurId));
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> lister(String utilisateurId, Boolean lue, int page) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "page doit être positive ou nulle");
        }
        Pageable demande = PageRequest.of(page, TAILLE_PAGE);
        List<Notification> resultat = lue == null
                ? notifications.findByDestinataireIdOrderByDateCreationDescIdDesc(utilisateurId, demande)
                : notifications.findByDestinataireIdAndLueOrderByDateCreationDescIdDesc(utilisateurId, lue, demande);
        return resultat.stream().map(NotificationDto::depuis).toList();
    }

    @Transactional(readOnly = true)
    public long compterNonLues(String utilisateurId) {
        return notifications.countByDestinataireIdAndLueFalse(utilisateurId);
    }

    @Transactional
    public NotificationDto marquerLue(Long id, String utilisateurId) {
        Notification notification = trouver(id, utilisateurId);
        notification.marquerLue();
        return NotificationDto.depuis(notification);
    }

    @Transactional
    public void toutMarquerLu(String utilisateurId) {
        notifications.findByDestinataireIdAndLueFalse(utilisateurId).forEach(Notification::marquerLue);
    }

    @Transactional
    public void supprimer(Long id, String utilisateurId) {
        Notification notification = trouver(id, utilisateurId);
        envois.deleteByNotification_Id(id);
        notifications.delete(notification);
    }

    private Notification trouver(Long id, String utilisateurId) {
        Notification notification = notifications.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification introuvable : " + id));
        if (!notification.getDestinataireId().equals(utilisateurId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette notification est à un autre utilisateur");
        }
        return notification;
    }
}
