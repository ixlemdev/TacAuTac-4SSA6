package com.tacautac.seance.dto;

import org.springframework.core.io.Resource;

public record AudioDto(Resource fichier, String typeMime) {
}
