package com.tacautac.seance.dto;

import com.tacautac.seance.entity.SeanceEntrainement;

public record SeanceDetailDto(SeanceEntrainement seance, ProfilDto profil, SujetDto sujet) {
}
