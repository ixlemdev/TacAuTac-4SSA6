package com.tacautac.seance.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/** L'apprenant n'est pas demande : c'est celui du jeton. Avec examenId, la seance fait partie d'un examen de MS4. */
public record CreationSeanceRequest(@NotNull Long sujetId, LocalDateTime dateDebut, Long examenId) {
}
