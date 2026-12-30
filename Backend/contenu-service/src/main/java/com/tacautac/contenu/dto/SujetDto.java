package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.QuestionRelance;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.entity.TypeTache;
import java.util.Comparator;
import java.util.List;

/** Détail d'un sujet. MS3 et MS4 lisent ces champs : ne pas les renommer. */
public record SujetDto(Long id, String titre, Langue langue, NiveauCecrl niveau, TypeTache typeTache,
                       String certification, String consigne, String documentDeclencheur,
                       Integer tempsPreparationSec, Integer tempsParoleSec, boolean actif, String formateurId,
                       List<RelanceDto> relances) {

    public static SujetDto depuis(Sujet s) {
        return new SujetDto(s.getId(), s.getTitre(), s.getLangue(), s.getNiveau(), s.getTypeTache(),
                s.getCertification(), s.getConsigne(), s.getDocumentDeclencheur(), s.getTempsPreparationSec(),
                s.getTempsParoleSec(), s.isActif(), s.getFormateurId(),
                s.getRelances().stream().sorted(Comparator.comparing(QuestionRelance::getOrdre))
                        .map(RelanceDto::depuis).toList());
    }
}
