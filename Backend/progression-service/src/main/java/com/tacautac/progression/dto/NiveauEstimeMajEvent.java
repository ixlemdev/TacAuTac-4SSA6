package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Événement Kafka niveau.estime.maj produit par MS5 → consommé par MS1 et MS6.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NiveauEstimeMajEvent {
    private String apprenantId;
    private Langue langue;
    private NiveauCecrl ancienNiveau;
    private NiveauCecrl nouveauNiveau;
}
