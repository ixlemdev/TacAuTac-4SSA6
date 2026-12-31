package com.tacautac.notification.dto;

/** Topic analyse.terminee */
public record AnalyseTermineeEvent(String analyseId, String apprenantId, String contexte, Double scoreGlobal) {
}
