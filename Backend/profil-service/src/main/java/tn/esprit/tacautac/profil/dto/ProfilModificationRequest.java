package tn.esprit.tacautac.profil.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;

public record ProfilModificationRequest(
        @NotNull Langue langueCible,
        @NotNull NiveauCecrl niveauCible,
        @Size(max = 60) String certificationVisee) {
}
