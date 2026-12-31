package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SuiviApprenantDTO {
    private Long id;
    private String apprenantId;
    private Langue langue;
    private NiveauCecrl niveauCible;
    private NiveauCecrl niveauEstime;
    /** 0 = atteint, négatif = en dessous */
    private Integer ecartCible;
    private Map<String, Double> moyennesParCritere;
    private Integer nbSeances;
    private LocalDateTime derniereActivite;
}
