package com.tacautac.notification.dto;

/** Topic alerte.creee */
public record AlerteCreeeEvent(String alerteId, String apprenantId, String type, String message) {
}
