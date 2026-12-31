package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Topic niveau.estime.maj */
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
