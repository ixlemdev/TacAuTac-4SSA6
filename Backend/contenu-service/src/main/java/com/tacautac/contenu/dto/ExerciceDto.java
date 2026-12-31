package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Critere;
import com.tacautac.contenu.entity.Exercice;

public record ExerciceDto(Long id, Long moduleId, String titre, Critere critereCible, Integer ordre,
                          SujetResumeDto sujet) {

    public static ExerciceDto depuis(Exercice e) {
        return new ExerciceDto(e.getId(), e.getModule().getId(), e.getTitre(), e.getCritereCible(), e.getOrdre(),
                SujetResumeDto.depuis(e.getSujet()));
    }
}
