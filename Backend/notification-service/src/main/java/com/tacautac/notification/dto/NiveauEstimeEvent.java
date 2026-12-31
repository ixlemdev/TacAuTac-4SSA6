package com.tacautac.notification.dto;

/** Topic niveau.estime.maj */
public record NiveauEstimeEvent(String apprenantId, String langue, String ancienNiveau, String nouveauNiveau) {
}
