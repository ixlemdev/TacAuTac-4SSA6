package tn.esprit.tacautac.profil.dto;

import java.time.LocalDateTime;

public record Erreur(LocalDateTime timestamp, int status, String erreur, String message, String chemin) {
}
