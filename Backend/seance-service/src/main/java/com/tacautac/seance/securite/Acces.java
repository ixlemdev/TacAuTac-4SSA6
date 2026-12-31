package com.tacautac.seance.securite;

import com.tacautac.seance.client.ProfilClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class Acces {

    private final ProfilClient profilClient;

    public Acces(ProfilClient profilClient) {
        this.profilClient = profilClient;
    }

    /** sub Keycloak */
    public String id() {
        return utilisateur().getName();
    }

    public boolean aRole(String role) {
        return utilisateur().getAuthorities().stream()
                .anyMatch(autorite -> autorite.getAuthority().equals("ROLE_" + role));
    }

    /** Ecriture : l'apprenant de la seance uniquement. */
    public void verifierProprietaire(String apprenantId) {
        if (!id().equals(apprenantId)) {
            throw refus();
        }
    }

    /** Lecture : l'apprenant, un ADMIN, ou un FORMATEUR de son groupe (MS1). */
    public void verifierLecture(String apprenantId) {
        if (id().equals(apprenantId) || aRole("ADMIN")) {
            return;
        }
        if (aRole("FORMATEUR") && !profilClient.groupesCommuns(id(), apprenantId).isEmpty()) {
            return;
        }
        throw refus();
    }

    private Authentication utilisateur() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private ResponseStatusException refus() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "Cette séance appartient à un autre apprenant");
    }
}
