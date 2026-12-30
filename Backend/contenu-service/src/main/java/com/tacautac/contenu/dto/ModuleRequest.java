package com.tacautac.contenu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Sans "ordre", le module est placé à la fin du parcours. */
public record ModuleRequest(@NotBlank @Size(max = 150) String titre, @Positive Integer ordre) {
}
