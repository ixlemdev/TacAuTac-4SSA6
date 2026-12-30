package com.tacautac.notification.dto;

/** Message lu dans analyse.terminee (les autres clés du JSON sont ignorées). */
public record AnalyseTermineeEvent(String analyseId, String apprenantId, String contexte, Double scoreGlobal) {
}
