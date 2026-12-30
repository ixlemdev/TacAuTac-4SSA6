package tn.esprit.tacautac.profil.dto;

import jakarta.validation.constraints.NotBlank;

public record AjoutMembreRequest(@NotBlank String profilId) {
}
