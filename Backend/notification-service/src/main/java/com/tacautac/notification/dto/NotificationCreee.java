package com.tacautac.notification.dto;

/** Événement interne : déclenche l'envoi en temps réel. */
public record NotificationCreee(String destinataireId, NotificationDto notification) {
}
