package com.tacautac.notification.securite;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Profil "dev" uniquement, comme dans MS1 : lit l'utilisateur dans X-Utilisateur-Id et X-Utilisateur-Roles
 * (rôles séparés par des virgules), pour tester sans Keycloak.
 */
public class FiltreEnTetes extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest requete, HttpServletResponse reponse, FilterChain suite)
            throws ServletException, IOException {
        String id = requete.getHeader("X-Utilisateur-Id");
        if (id != null && !id.isBlank()) {
            SecurityContext contexte = SecurityContextHolder.createEmptyContext();
            contexte.setAuthentication(new UsernamePasswordAuthenticationToken(id, null,
                    roles(requete.getHeader("X-Utilisateur-Roles"))));
            SecurityContextHolder.setContext(contexte);
        }
        suite.doFilter(requete, reponse);
    }

    private static List<SimpleGrantedAuthority> roles(String enTete) {
        return enTete == null ? List.of() : Arrays.stream(enTete.split(","))
                .map(String::trim)
                .filter(role -> !role.isEmpty())
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.toUpperCase()))
                .toList();
    }
}
