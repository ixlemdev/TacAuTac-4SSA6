package com.tacautac.progression.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO simplifié représentant un membre de groupe retourné par MS1 (profil-service).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfilDTO {
    private String id;
    private String nom;
    private String prenom;
    private String email;
    private String niveauActuel;
}
