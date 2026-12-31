package com.tacautac.notification.dto;

/** Topic examen.termine */
public record ExamenTermineEvent(String examenId, String apprenantId, String certification, Double noteEstimee,
                                 String niveauAtteint) {
}
