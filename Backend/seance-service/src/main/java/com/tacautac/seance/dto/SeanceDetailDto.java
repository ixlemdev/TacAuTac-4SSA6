package com.tacautac.seance.dto;

import com.tacautac.seance.entity.SeanceEntrainement;

/** Une séance enrichie avec le profil (MS1) et le sujet (MS2). */
public record SeanceDetailDto(SeanceEntrainement seance, ProfilDto profil, SujetDto sujet) {
}
