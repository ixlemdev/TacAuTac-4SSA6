package tn.esprit.tacautac.profil.securite;

import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Lit les rôles du realm dans le claim Keycloak realm_access.roles. */
public final class KeycloakRoles {

    private KeycloakRoles() {
    }

    public static Set<String> roles(Jwt jwt) {
        Object realmAccess = jwt.getClaim("realm_access");
        if (realmAccess instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
            return roles.stream().map(Object::toString).map(String::toUpperCase).collect(Collectors.toSet());
        }
        return Set.of();
    }
}
