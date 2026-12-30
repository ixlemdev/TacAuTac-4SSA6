package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.TypeAlerte;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * DTO Alerte : données retournées par l'API REST.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlerteDTO {
    private Long id;
    private String apprenantId;
    private TypeAlerte type;
    private String message;
    private LocalDateTime date;
    private boolean traitee;
}
