package tn.esprit.oralup.profil.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de POST /api/groupes/{id}/membres. */
public record AjoutMembreRequest(@NotNull Long profilId) {
}
