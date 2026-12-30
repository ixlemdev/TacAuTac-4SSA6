package com.tacautac.progression.dto;

import com.tacautac.progression.domain.enums.TypeAlerte;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Événement Kafka alerte.creee produit par MS5 → consommé par MS6 (notification-service).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlerteCreeeEvent {
    private Long alerteId;
    private String apprenantId;
    private TypeAlerte type;
    private String message;
    private LocalDateTime date;
}
