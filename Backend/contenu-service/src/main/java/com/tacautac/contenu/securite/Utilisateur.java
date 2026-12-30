package com.tacautac.contenu.securite;

import com.tacautac.contenu.exception.AccesRefuseException;
import org.springframework.security.core.Authentication;

/** Utilisateur connecté : id est le sub du jeton Keycloak. */
public record Utilisateur(String id, boolean admin) {

    public static Utilisateur depuis(Authentication authentification) {
        boolean admin = authentification.getAuthorities().stream()
                .anyMatch(role -> role.getAuthority().equals("ROLE_ADMIN"));
        return new Utilisateur(authentification.getName(), admin);
    }

    public void verifierAuteur(String auteurId) {
        if (!id.equals(auteurId)) {
            throw new AccesRefuseException("Réservé à l'auteur");
        }
    }

    public void verifierAuteurOuAdmin(String auteurId) {
        if (!admin) {
            verifierAuteur(auteurId);
        }
    }
}
