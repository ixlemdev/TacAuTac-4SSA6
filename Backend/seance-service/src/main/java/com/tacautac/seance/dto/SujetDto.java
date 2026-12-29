package com.tacautac.seance.dto;

import com.tacautac.seance.entity.Langue;
import com.tacautac.seance.entity.NiveauCecrl;

public record SujetDto(Long id, String titre, Langue langue, NiveauCecrl niveau, String consigne, Integer tempsParoleSec, boolean actif) {
}
