package com.tacautac.seance.securite;

import com.tacautac.seance.client.ProfilClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Qui a le droit de toucher a quelle seance ? L'utilisateur est lu dans le jeton, jamais dans la requete. */
@Component
public class Acces {

    private final ProfilClient profilClient;

    public Acces(ProfilClient profilClient) {
        this.profilClient = profilClient;
    }

    /** Identifiant Keycloak (sub) de l'utilisateur connecte. */
    public String id() {
        return utilisateur().getName();
    }

    public boolean aRole(String role) {
        return utilisateur().getAuthorities().stream()
                .anyMatch(autorite -> autorite.getAuthority().equals("ROLE_" + role));
    }

    /** Deposer, modifier, supprimer : seulement l'apprenant a qui appartient la seance. */
    public void verifierProprietaire(String apprenantId) {
        if (!id().equals(apprenantId)) {
            throw refus();
        }
    }

    /** Lire : l'apprenant lui-meme, un ADMIN, ou un FORMATEUR qui l'a dans un de ses groupes (demande a MS1). */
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
