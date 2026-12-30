package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import com.tacautac.progression.domain.enums.SourceScore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Événement Kafka analyse.terminee reçu depuis MS-IA (analyse-service).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyseResultatEvent {
    private String analyseId;
    private Long enregistrementId;
    private String apprenantId;
    private Langue langue;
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
}
