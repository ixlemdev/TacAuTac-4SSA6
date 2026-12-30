package com.tacautac.notification.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

/** Exemple : {"jours":["MONDAY","THURSDAY"],"heure":"18:30"}. Sans "actif", le rappel est actif. */
public record RappelRequest(@NotEmpty(message = "au moins un jour") Set<@NotNull DayOfWeek> jours,
                            @NotNull LocalTime heure, Boolean actif) {
}
