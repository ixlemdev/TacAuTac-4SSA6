package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.entity.TypeTache;

/** Sujet dans une liste ou dans un exercice, sans ses relances. */
public record SujetResumeDto(Long id, String titre, Langue langue, NiveauCecrl niveau, TypeTache typeTache,
                             String certification, String consigne, Integer tempsParoleSec, boolean actif) {

    public static SujetResumeDto depuis(Sujet s) {
        return new SujetResumeDto(s.getId(), s.getTitre(), s.getLangue(), s.getNiveau(), s.getTypeTache(),
                s.getCertification(), s.getConsigne(), s.getTempsParoleSec(), s.isActif());
    }
}
