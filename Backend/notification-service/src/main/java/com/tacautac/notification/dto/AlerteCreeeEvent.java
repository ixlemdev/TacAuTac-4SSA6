package com.tacautac.notification.dto;

/** Message lu dans alerte.creee */
public record AlerteCreeeEvent(String alerteId, String apprenantId, String type, String message) {
}
