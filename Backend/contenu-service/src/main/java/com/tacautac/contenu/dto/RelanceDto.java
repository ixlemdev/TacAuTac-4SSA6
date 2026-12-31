package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.QuestionRelance;

public record RelanceDto(Long id, String texte, Integer ordre) {

    public static RelanceDto depuis(QuestionRelance r) {
        return new RelanceDto(r.getId(), r.getTexte(), r.getOrdre());
    }
}
