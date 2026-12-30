package tn.esprit.tacautac.profil.dto;

import tn.esprit.tacautac.profil.entity.NiveauCecrl;

public record MembreResponse(
        String id,
        String nom,
        String prenom,
        NiveauCecrl niveauCible,
        NiveauCecrl niveauActuel) {
}
