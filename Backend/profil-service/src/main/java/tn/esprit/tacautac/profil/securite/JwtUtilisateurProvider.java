package tn.esprit.tacautac.profil.securite;

import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import tn.esprit.tacautac.profil.exception.NonAuthentifieException;

/** Lit l'utilisateur dans le JWT Keycloak validé par Spring Security. */
@Component
@Profile("!dev")
public class JwtUtilisateurProvider implements UtilisateurCourantProvider {

    @Override
    public UtilisateurCourant courant() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            throw new NonAuthentifieException("Jeton JWT absent");
        }
        return new UtilisateurCourant(
                jwt.getSubject(),
                jwt.getClaimAsString("family_name"),
                jwt.getClaimAsString("given_name"),
                jwt.getClaimAsString("email"),
                KeycloakRoles.roles(jwt));
    }
}
