package com.tacautac.seance.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** L'apprenant vient du jeton. examenId : seance liee a un examen de MS4. */
public record CreationSeanceRequest(@NotNull Long sujetId, LocalDateTime dateDebut, Long examenId) {
}
