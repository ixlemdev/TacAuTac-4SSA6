package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Critere;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Sans "ordre", l'exercice est placé à la fin du module. */
public record ExerciceRequest(@NotBlank @Size(max = 150) String titre, @NotNull Long sujetId, Critere critereCible,
                              @Positive Integer ordre) {
}
