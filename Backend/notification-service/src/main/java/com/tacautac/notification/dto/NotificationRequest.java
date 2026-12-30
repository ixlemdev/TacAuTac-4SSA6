package com.tacautac.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Message envoyé par un administrateur à un utilisateur. Le lien est un chemin de l'application, ou absent. */
public record NotificationRequest(@NotBlank @Size(max = 255) String destinataireId,
                                  @NotBlank @Size(max = 120) String titre,
                                  @NotBlank @Size(max = 1000) String message,
                                  @Size(max = 255) @Pattern(regexp = "/([^/].*)?") String lien) {
}
