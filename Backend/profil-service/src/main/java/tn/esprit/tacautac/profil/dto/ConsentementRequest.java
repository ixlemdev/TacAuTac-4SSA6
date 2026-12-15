package tn.esprit.tacautac.profil.dto;

import jakarta.validation.constraints.NotNull;

public record ConsentementRequest(@NotNull Boolean consentementVocal) {
}
