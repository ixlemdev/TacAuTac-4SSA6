package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.NiveauCecrl;
import com.tacautac.progression.domain.enums.SourceScore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO HistoriqueScore : données retournées par l'API REST.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HistoriqueScoreDTO {
    private Long id;
    private String apprenantId;
    private String analyseId;
    private Long enregistrementId;
    private SourceScore source;
    private NiveauCecrl niveauSujet;
    private LocalDateTime date;
    private Double scorePrononciation;
    private Double scoreFluidite;
    private Double scoreIntonation;
    private Double scoreLexique;
    private Double scoreGrammaire;
    private Double scoreCoherence;
    private Double scoreGlobal;
    private boolean valideParFormateur;
}
