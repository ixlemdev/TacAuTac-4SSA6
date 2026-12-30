package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Parcours;

/** Parcours dans une liste, sans ses modules. */
public record ParcoursResumeDto(Long id, String titre, Langue langue, NiveauCecrl niveauCible, String formateurId) {

    public static ParcoursResumeDto depuis(Parcours p) {
        return new ParcoursResumeDto(p.getId(), p.getTitre(), p.getLangue(), p.getNiveauCible(), p.getFormateurId());
    }
}
