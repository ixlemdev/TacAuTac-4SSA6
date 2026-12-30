package com.tacautac.notification.dto;

/** Ce que MS6 garde du JSON de profil-service (les autres clés sont ignorées). */
public record ProfilDto(String id, String email, String prenom) {
}
