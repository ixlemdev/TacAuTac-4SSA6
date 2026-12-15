package tn.esprit.tacautac.profil.securite;

import java.util.Set;

/**
 * Utilisateur qui fait la requête. En pièce 2 il vient d'en-têtes HTTP de test ;
 * en pièce 4 il viendra du JWT Keycloak (sub, given_name, family_name, email, realm_access.roles).
 */
public record UtilisateurCourant(String id, String nom, String prenom, String email, Set<String> roles) {

    public static final String APPRENANT = "APPRENANT";
    public static final String FORMATEUR = "FORMATEUR";
    public static final String ADMIN = "ADMIN";
    /** Rôle technique des jetons de service (client credentials). */
    public static final String SERVICE = "SERVICE";

    public boolean aRole(String role) {
        return roles != null && roles.contains(role);
    }

    public boolean estAdmin() {
        return aRole(ADMIN);
    }

    public boolean estFormateur() {
        return aRole(FORMATEUR);
    }

    public boolean estService() {
        return aRole(SERVICE);
    }
}
