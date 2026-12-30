package com.tacautac.seance.dto;

import com.tacautac.seance.entity.StatutSeance;
import jakarta.validation.constraints.NotNull;

/** Corps du PATCH statut : {"statut":"TERMINEE"}. */
public record StatutRequest(@NotNull StatutSeance statut) {
}
