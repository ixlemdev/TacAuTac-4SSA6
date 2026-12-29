package com.tacautac.seance.dto;

import com.tacautac.seance.entity.Langue;
import com.tacautac.seance.entity.NiveauCecrl;

/** Ce que seance-service garde du JSON renvoyé par profil-service (les autres clés sont ignorées). */
public record ProfilDto(String id, String nom, String prenom, Langue langueCible, NiveauCecrl niveauCible,
                        NiveauCecrl niveauActuel, boolean consentementVocal) {
}
