package com.tacautac.notification.dto;

/** Message lu dans examen.termine */
public record ExamenTermineEvent(String examenId, String apprenantId, String certification, Double noteEstimee,
                                 String niveauAtteint) {
}
