package com.tacautac.contenu.dto;

import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.TypeTache;

/** Message écrit dans sujet.cree */
public record SujetCreeEvent(Long sujetId, String titre, Langue langue, NiveauCecrl niveau, TypeTache typeTache,
                             String certification, String formateurId) {
}
