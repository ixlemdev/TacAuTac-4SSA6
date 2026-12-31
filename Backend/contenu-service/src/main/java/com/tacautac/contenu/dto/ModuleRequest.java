package com.tacautac.contenu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Sans ordre : à la fin du parcours. */
public record ModuleRequest(@NotBlank @Size(max = 150) String titre, @Positive Integer ordre) {
}
