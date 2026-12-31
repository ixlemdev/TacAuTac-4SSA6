package com.tacautac.seance.dto;

/** Message lu dans analyse.terminee et analyse.validee */
public record AnalyseTermineeEvent(String analyseId, Long enregistrementId, Double scoreGlobal) {
}