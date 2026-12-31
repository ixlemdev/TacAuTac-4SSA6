package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Niveau CECRL estimé d'un apprenant pour une langue donnée (appelé par MS1)")
public class NiveauProgressionResponse {
    private String apprenantId;
    private Langue langue;
    private NiveauCecrl niveau;
}
