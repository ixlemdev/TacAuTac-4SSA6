package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Parcours;
import java.util.List;

/** Un parcours avec ses modules et leurs exercices. */
public record ParcoursDto(Long id, String titre, Langue langue, NiveauCecrl niveauCible, String formateurId,
                          List<ModuleDto> modules) {

    public static ParcoursDto depuis(Parcours p) {
        return new ParcoursDto(p.getId(), p.getTitre(), p.getLangue(), p.getNiveauCible(), p.getFormateurId(),
                p.getModules().stream().map(ModuleDto::depuis).toList());
    }
}
