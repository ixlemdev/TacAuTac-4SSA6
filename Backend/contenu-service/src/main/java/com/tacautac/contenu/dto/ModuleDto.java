package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.ModuleParcours;
import java.util.List;

public record ModuleDto(Long id, Long parcoursId, String titre, Integer ordre, List<ExerciceDto> exercices) {

    public static ModuleDto depuis(ModuleParcours m) {
        return new ModuleDto(m.getId(), m.getParcours().getId(), m.getTitre(), m.getOrdre(),
                m.getExercices().stream().map(ExerciceDto::depuis).toList());
    }
}
