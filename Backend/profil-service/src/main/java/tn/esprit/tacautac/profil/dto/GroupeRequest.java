package tn.esprit.tacautac.profil.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;

public record GroupeRequest(
        @NotBlank @Size(max = 80) String nom,
        @NotNull Langue langue,
        @NotNull NiveauCecrl niveau,
        @NotBlank String formateurId,
        @NotNull Long etablissementId) {
}
