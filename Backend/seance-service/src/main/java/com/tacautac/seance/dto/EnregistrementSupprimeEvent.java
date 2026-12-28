package com.tacautac.seance.dto;

/** Message écrit dans enregistrement.supprime */
public record EnregistrementSupprimeEvent(Long enregistrementId, String analyseId, String apprenantId) {
}