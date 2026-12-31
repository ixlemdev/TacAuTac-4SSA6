package com.tacautac.progression.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Topic analyse.validee */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalyseValideeEvent {
    private String analyseId;
    private Long enregistrementId;
    private String apprenantId;
    @JsonAlias("scorePrononciation")
    private Double prononciation;
    @JsonAlias("scoreFluidite")
    private Double fluidite;
    @JsonAlias("scoreIntonation")
    private Double intonation;
    @JsonAlias("scoreLexique")
    private Double lexique;
    @JsonAlias("scoreGrammaire")
    private Double grammaire;
    @JsonAlias("scoreCoherence")
    private Double coherence;
    private Double scoreGlobal;
    private String formateurId;
}
