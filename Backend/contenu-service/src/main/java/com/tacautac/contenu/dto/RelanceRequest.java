package com.tacautac.contenu.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Sans ordre : position dans la liste. */
public record RelanceRequest(@NotBlank @Size(max = 500) String texte, @Positive Integer ordre) {
}
