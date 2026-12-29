package com.tacautac.seance.dto;

/** Message lu dans analyse.echouee */
public record AnalyseEchoueeEvent(Long enregistrementId, String raison) {
}