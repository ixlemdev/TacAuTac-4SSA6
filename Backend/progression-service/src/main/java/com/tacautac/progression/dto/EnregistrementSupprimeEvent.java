package com.tacautac.progression.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Événement Kafka enregistrement.supprime émis par MS3 (droit à l'effacement / RGPD).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnregistrementSupprimeEvent {
    private Long enregistrementId;
    private String analyseId;
    private String apprenantId;
}
