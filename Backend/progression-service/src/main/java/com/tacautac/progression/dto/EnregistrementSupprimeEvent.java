package com.tacautac.progression.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Topic enregistrement.supprime */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnregistrementSupprimeEvent {
    private Long enregistrementId;
    private String analyseId;
    private String apprenantId;
}
