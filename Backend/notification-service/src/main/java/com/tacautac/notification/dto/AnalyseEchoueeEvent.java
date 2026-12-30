package com.tacautac.notification.dto;

/** Message lu dans analyse.echouee */
public record AnalyseEchoueeEvent(Long enregistrementId, String apprenantId, String raison) {
}
