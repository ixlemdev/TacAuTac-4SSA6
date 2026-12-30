package com.tacautac.progression.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Événement Kafka analyse.validee émis par MS-IA quand un formateur ajuste/valide une note.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyseValideeEvent {
    private String analyseId;
    private Long enregistrementId;
    private String apprenantId;
    private Double scorePrononciation;
    private Double scoreFluidite;
    private Double scoreIntonation;
    private Double scoreLexique;
    private Double scoreGrammaire;
    private Double scoreCoherence;
    private Double scoreGlobal;
    private String formateurId;
}
