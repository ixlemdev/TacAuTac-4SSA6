package com.tacautac.seance.dto;

/** Topic enregistrement.supprime */
public record EnregistrementSupprimeEvent(Long enregistrementId, String analyseId, String apprenantId) {
}