package com.tacautac.notification.dto;

/** Message lu dans analyse.validee */
public record AnalyseValideeEvent(String analyseId, String apprenantId, String formateurId) {
}
