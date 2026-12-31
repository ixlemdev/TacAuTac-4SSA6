package com.tacautac.seance.dto;

/** Topic analyse.terminee */
public record AnalyseTermineeEvent(String analyseId, Long enregistrementId, Double scoreGlobal) {
}