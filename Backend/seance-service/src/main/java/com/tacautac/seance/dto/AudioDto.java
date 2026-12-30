package com.tacautac.seance.dto;

import org.springframework.core.io.Resource;

/** Le fichier audio et son type, par exemple audio/webm. */
public record AudioDto(Resource fichier, String typeMime) {
}
