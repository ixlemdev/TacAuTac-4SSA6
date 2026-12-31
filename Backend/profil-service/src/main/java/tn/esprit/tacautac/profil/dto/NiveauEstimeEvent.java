package tn.esprit.tacautac.profil.dto;

import tn.esprit.tacautac.profil.entity.Langue;
import tn.esprit.tacautac.profil.entity.NiveauCecrl;

/** Topic niveau.estime.maj */
public record NiveauEstimeEvent(
        String apprenantId,
        Langue langue,
        NiveauCecrl ancienNiveau,
        NiveauCecrl nouveauNiveau) {
}
