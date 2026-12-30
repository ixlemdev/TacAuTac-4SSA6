package com.tacautac.notification.dto;

import com.tacautac.notification.entity.PreferenceNotification;
import com.tacautac.notification.entity.TypeNotification;
import jakarta.validation.constraints.NotNull;
import java.util.Set;

/** Sert de réponse au GET et de corps au PUT. */
public record PreferenceDto(@NotNull Boolean emailActif, @NotNull Boolean tempsReelActif,
                            @NotNull Set<@NotNull TypeNotification> typesDesactives) {

    public static PreferenceDto depuis(PreferenceNotification p) {
        return new PreferenceDto(p.isEmailActif(), p.isTempsReelActif(), Set.copyOf(p.getTypesDesactives()));
    }
}
