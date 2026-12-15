package tn.esprit.tacautac.profil.dto;

import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;

/** Événement publié par MS5 sur le topic niveau.estime.maj. */
public record NiveauEstimeEvent(
        String apprenantId,
        Langue langue,
        NiveauCecrl ancienNiveau,
        NiveauCecrl nouveauNiveau) {
}
