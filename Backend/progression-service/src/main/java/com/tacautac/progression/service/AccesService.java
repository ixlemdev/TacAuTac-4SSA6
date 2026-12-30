package com.tacautac.progression.service;

import com.tacautac.progression.client.ProfilFeignClient;
import com.tacautac.progression.domain.entity.Alerte;
import com.tacautac.progression.repository.AlerteRepository;
import com.tacautac.progression.dto.GroupeDTO;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Un formateur ne voit que les apprenants et les groupes dont il s'occupe (groupes demandés à MS1). */
@Service
@RequiredArgsConstructor
public class AccesService {

    private final ProfilFeignClient profilClient;
    private final AlerteRepository alerteRepo;

    /** L'apprenant lui-même, un ADMIN, ou un FORMATEUR qui a cet apprenant dans un de ses groupes. */
    public void verifierApprenant(String apprenantId) {
        Authentication utilisateur = utilisateur();
        if (utilisateur.getName().equals(apprenantId) || aRole(utilisateur, "ADMIN")) {
            return;
        }
        if (!aRole(utilisateur, "FORMATEUR")) {
            throw new AccessDeniedException("Cette progression appartient à un autre apprenant");
        }
        List<GroupeDTO> communs = profilClient.rechercherGroupes(utilisateur.getName(), apprenantId);
        if (communs == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "profil-service est indisponible : impossible de vérifier le groupe");
        }
        if (communs.isEmpty()) {
            throw new AccessDeniedException("Cet apprenant n'est dans aucun de vos groupes");
        }
    }

    /** Si MS1 est arrêté, on laisse passer : la synthèse sera vide, sans aucune donnée d'apprenant. */
    public void verifierGroupe(Long groupeId) {
        Authentication utilisateur = utilisateur();
        if (aRole(utilisateur, "ADMIN")) {
            return;
        }
        List<GroupeDTO> miens = profilClient.rechercherGroupes(utilisateur.getName(), null);
        if (miens != null && miens.stream().noneMatch(groupe -> groupeId.equals(groupe.id()))) {
            throw new AccessDeniedException("Ce groupe n'est pas le vôtre");
        }
    }

    public void verifierAlerte(Long alerteId) {
        Alerte alerte = alerteRepo.findAvecSuiviById(alerteId)
                .orElseThrow(() -> new EntityNotFoundException("Alerte non trouvée id=" + alerteId));
        verifierApprenant(alerte.getSuivi().getApprenantId());
    }

    private static Authentication utilisateur() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private static boolean aRole(Authentication utilisateur, String role) {
        return utilisateur.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}
