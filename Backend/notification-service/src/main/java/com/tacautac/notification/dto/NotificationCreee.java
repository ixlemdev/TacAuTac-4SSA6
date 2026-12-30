package com.tacautac.notification.dto;

/** Événement interne à MS6 : une notification vient d'être enregistrée, on peut l'envoyer en temps réel. */
public record NotificationCreee(String destinataireId, NotificationDto notification) {
}
