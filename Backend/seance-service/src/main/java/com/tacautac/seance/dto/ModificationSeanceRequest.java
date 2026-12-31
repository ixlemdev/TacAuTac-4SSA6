package com.tacautac.seance.dto;

import com.tacautac.seance.entity.StatutSeance;
import java.time.LocalDateTime;

/** Champ absent = non modifié. Seul statut accepté : TERMINEE. */
public record ModificationSeanceRequest(LocalDateTime dateDebut, StatutSeance statut) {
}
