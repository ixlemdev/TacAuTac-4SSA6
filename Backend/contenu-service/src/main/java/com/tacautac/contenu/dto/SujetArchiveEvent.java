package com.tacautac.contenu.dto;

/** Message écrit dans sujet.archive */
public record SujetArchiveEvent(Long sujetId, String titre, String formateurId) {
}
