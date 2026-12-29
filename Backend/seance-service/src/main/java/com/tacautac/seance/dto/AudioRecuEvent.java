package com.tacautac.seance.dto;

import com.tacautac.seance.entity.ContexteSeance;
import com.tacautac.seance.entity.Langue;
import com.tacautac.seance.entity.NiveauCecrl;

public record AudioRecuEvent(
        Long enregistrementId,
        Long seanceId,
        String apprenantId,
        Langue langue,
        NiveauCecrl niveau,
        Long sujetId,
        ContexteSeance contexte,
        Long examenId,
        String dateDepot) {
}