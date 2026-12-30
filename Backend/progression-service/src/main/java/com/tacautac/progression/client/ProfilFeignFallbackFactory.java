package com.tacautac.progression.client;

import com.tacautac.progression.dto.GroupeDTO;
import com.tacautac.progression.dto.ProfilDTO;
import feign.FeignException;
import jakarta.persistence.EntityNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Fallback Resilience4j si MS1 (profil-service) est indisponible.
 * Retourne null (et non une liste vide) pour ne pas confondre « MS1 arrêté » et « aucun membre ».
 */
@Component
@Slf4j
public class ProfilFeignFallbackFactory implements FallbackFactory<ProfilFeignClient> {

    @Override
    public ProfilFeignClient create(Throwable cause) {
        return new ProfilFeignClient() {
            @Override
            public List<ProfilDTO> getGroupeMembres(Long groupeId) {
                if (cause instanceof FeignException.NotFound) {
                    throw new EntityNotFoundException("Groupe introuvable : " + groupeId);
                }
                log.warn("[Feign Fallback] profil-service indisponible pour groupeId={} : {}", groupeId, cause.getMessage());
                return null;
            }

            @Override
            public List<GroupeDTO> rechercherGroupes(String formateurId, String membreId) {
                log.warn("[Feign Fallback] profil-service indisponible pour les groupes : {}", cause.getMessage());
                return null;
            }
        };
    }
}
