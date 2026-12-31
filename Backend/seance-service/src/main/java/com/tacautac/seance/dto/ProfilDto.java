package com.tacautac.seance.dto;

import com.tacautac.seance.entity.Langue;
import com.tacautac.seance.entity.NiveauCecrl;

public record ProfilDto(String id, String nom, String prenom, Langue langueCible, NiveauCecrl niveauCible,
                        NiveauCecrl niveauActuel, boolean consentementVocal) {
}
