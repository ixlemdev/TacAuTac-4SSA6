package tn.esprit.tacautac.profil.securite;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tn.esprit.tacautac.profil.exception.NonAuthentifieException;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** Profil dev : X-Utilisateur-Id (obligatoire), -Roles (séparés par des virgules), -Nom, -Prenom, -Email. */
@Component
@Profile("dev")
public class EnTetesUtilisateurProvider implements UtilisateurCourantProvider {

    private final HttpServletRequest requete;

    public EnTetesUtilisateurProvider(HttpServletRequest requete) {
        this.requete = requete;
    }

    @Override
    public UtilisateurCourant courant() {
        String id = requete.getHeader("X-Utilisateur-Id");
        if (id == null || id.isBlank()) {
            throw new NonAuthentifieException("En-tête X-Utilisateur-Id manquant");
        }
        String roles = requete.getHeader("X-Utilisateur-Roles");
        Set<String> ensembleRoles = roles == null ? Set.of() : Arrays.stream(roles.split(","))
                .map(String::trim).map(String::toUpperCase).filter(r -> !r.isEmpty())
                .collect(Collectors.toSet());
        return new UtilisateurCourant(id, requete.getHeader("X-Utilisateur-Nom"),
                requete.getHeader("X-Utilisateur-Prenom"), requete.getHeader("X-Utilisateur-Email"), ensembleRoles);
    }
}
