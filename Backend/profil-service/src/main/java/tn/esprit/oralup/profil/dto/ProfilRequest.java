package tn.esprit.oralup.profil.dto;

import tn.esprit.oralup.profil.enums.Langue;
import tn.esprit.oralup.profil.enums.NiveauCECRL;
import tn.esprit.oralup.profil.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Corps de POST /api/profils et PUT /api/profils/{id}. */
public record ProfilRequest(
        @NotBlank String keycloakId,
        @NotBlank String nom,
        @NotBlank String prenom,
        @NotBlank @Email String email,
        @NotNull Role role,
        Langue langueCible,
        NiveauCECRL niveauActuel,
        NiveauCECRL niveauCible,
        String certificationVisee) {
}
