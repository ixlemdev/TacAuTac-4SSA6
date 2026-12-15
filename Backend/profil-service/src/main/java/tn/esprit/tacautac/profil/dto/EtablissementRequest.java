package tn.esprit.tacautac.profil.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EtablissementRequest(
        @NotBlank @Size(max = 120) String nom,
        @NotBlank @Size(max = 80) String ville) {
}
