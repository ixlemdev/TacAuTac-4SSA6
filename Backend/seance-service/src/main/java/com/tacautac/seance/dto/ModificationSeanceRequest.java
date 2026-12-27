package com.tacautac.seance.dto;

import com.tacautac.seance.entity.StatutSeance;
import java.time.LocalDateTime;

/** Corps du PUT : un champ absent n'est pas modifié. Le seul statut accepté est TERMINEE (clôture). */
public record ModificationSeanceRequest(LocalDateTime dateDebut, StatutSeance statut) {
}
