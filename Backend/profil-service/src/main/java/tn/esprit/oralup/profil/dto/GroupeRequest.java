package tn.esprit.oralup.profil.dto;

import tn.esprit.oralup.profil.enums.Langue;
import tn.esprit.oralup.profil.enums.NiveauCECRL;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Corps de POST /api/groupes. */
public record GroupeRequest(
        @NotBlank String nom,
        @NotNull Langue langue,
        @NotNull NiveauCECRL niveau,
        @NotNull Long formateurId,
        Long etablissementId) {
}
