package com.tacautac.progression.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Corps de requête pour PATCH /api/progression/alertes/{id}.
 * Exemple : {"traitee": true}
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TraitementAlerteRequest {
    private Boolean traitee;
}
