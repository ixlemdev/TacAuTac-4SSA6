package com.tacautac.seance.dto;

import com.tacautac.seance.entity.StatutSeance;
import jakarta.validation.constraints.NotNull;

public record StatutRequest(@NotNull StatutSeance statut) {
}
