package tn.esprit.tacautac.profil.dto;

import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;

public record GroupeResponse(
        Long id,
        String nom,
        Langue langue,
        NiveauCecrl niveau,
        String formateurId,
        Long etablissementId,
        int nombreMembres) {
}
