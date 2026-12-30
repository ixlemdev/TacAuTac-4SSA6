package com.tacautac.notification.dto;

/** Message lu dans niveau.estime.maj */
public record NiveauEstimeEvent(String apprenantId, String langue, String ancienNiveau, String nouveauNiveau) {
}
