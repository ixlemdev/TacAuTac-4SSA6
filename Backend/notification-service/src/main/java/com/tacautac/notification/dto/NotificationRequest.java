package com.tacautac.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Envoyé par un administrateur. */
public record NotificationRequest(@NotBlank @Size(max = 255) String destinataireId,
                                  @NotBlank @Size(max = 120) String titre,
                                  @NotBlank @Size(max = 1000) String message,
                                  @Size(max = 255) @Pattern(regexp = "/([^/].*)?") String lien) {
}
