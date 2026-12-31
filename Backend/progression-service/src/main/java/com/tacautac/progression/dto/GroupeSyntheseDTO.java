package com.tacautac.progression.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** profilServiceDisponible = false si MS1 ne répond pas. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GroupeSyntheseDTO {
    private Long groupeId;
    private List<MembreSyntheseDTO> membres;
    private boolean profilServiceDisponible;
    private String message;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MembreSyntheseDTO {
        private String apprenantId;
        private String nom;
        private String prenom;
        private String niveauEstime;
        private Double scoreMoyenGlobal;
        /** HAUSSE, STABLE, BAISSE ou INCONNU */
        private String tendance;
        private Integer nbSeances;
    }
}
