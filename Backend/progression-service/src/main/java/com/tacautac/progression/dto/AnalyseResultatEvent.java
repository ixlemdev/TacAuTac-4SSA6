package com.tacautac.progression.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
 * Champs alignés sur le JSON publié par MS-IA : contexte, niveau, prononciation, etc.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnalyseResultatEvent {
    private String analyseId;
    private Long enregistrementId;
    private String apprenantId;
    private Langue langue;
    @JsonAlias("source")
    private SourceScore contexte;
    @JsonAlias("niveauSujet")
    private NiveauCecrl niveau;
    private LocalDateTime date;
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
}
