package tn.esprit.oralup.profil.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /api/profils/{id}/consentement. */
public record ConsentementRequest(@NotNull Boolean consentementVocal) {
}
