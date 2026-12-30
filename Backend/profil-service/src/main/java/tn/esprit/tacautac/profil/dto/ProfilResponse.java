package tn.esprit.tacautac.profil.dto;

import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;
import tn.esprit.tacautac.profil.entity.RoleMetier;

import java.time.LocalDateTime;

public record ProfilResponse(
        String id,
        String nom,
        String prenom,
        String email,
        RoleMetier role,
        Langue langueCible,
        NiveauCecrl niveauCible,
        NiveauCecrl niveauActuel,
        String certificationVisee,
        boolean consentementVocal,
        LocalDateTime dateConsentement) {
}
