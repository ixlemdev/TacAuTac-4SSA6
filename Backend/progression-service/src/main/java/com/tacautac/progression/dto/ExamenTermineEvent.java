package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Topic examen.termine */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamenTermineEvent {
    private Long examenId;
    private String apprenantId;
    private Langue langue;
    private String certification;
    private Double noteEstimee;
    private NiveauCecrl niveauAtteint;
}
