package tn.esprit.tacautac.profil.securite;

/** Donne l'utilisateur de la requête en cours. */
public interface UtilisateurCourantProvider {
    UtilisateurCourant courant();
}
