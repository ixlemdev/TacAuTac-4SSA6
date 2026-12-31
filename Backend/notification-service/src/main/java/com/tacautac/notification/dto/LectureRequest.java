package com.tacautac.notification.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** Une notification lue ne repasse pas en non lue. */
public record LectureRequest(@NotNull @AssertTrue(message = "lue doit valoir true") Boolean lue) {
}
