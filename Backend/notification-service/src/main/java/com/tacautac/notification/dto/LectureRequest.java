package com.tacautac.notification.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** Corps des PATCH : {"lue": true}. On ne peut pas remettre une notification en non lue. */
public record LectureRequest(@NotNull @AssertTrue(message = "lue doit valoir true") Boolean lue) {
}
