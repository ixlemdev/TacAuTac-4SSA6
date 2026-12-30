package com.tacautac.notification.dto;

import com.tacautac.notification.entity.Notification;
import com.tacautac.notification.entity.TypeNotification;
import java.time.LocalDateTime;

/** Ce que voit l'utilisateur : sans l'identifiant technique de l'événement Kafka. */
public record NotificationDto(Long id, TypeNotification type, String titre, String message, String lien, boolean lue,
                              LocalDateTime dateCreation, LocalDateTime dateLecture) {

    public static NotificationDto depuis(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getTitre(), n.getMessage(), n.getLien(), n.isLue(),
                n.getDateCreation(), n.getDateLecture());
    }
}
