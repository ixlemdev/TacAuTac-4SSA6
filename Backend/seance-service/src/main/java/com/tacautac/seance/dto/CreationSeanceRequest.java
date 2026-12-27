package com.tacautac.seance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record CreationSeanceRequest(@NotBlank String apprenantId, @NotNull Long sujetId, LocalDateTime dateDebut) {
}