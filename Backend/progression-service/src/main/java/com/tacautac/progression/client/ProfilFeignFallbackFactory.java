package com.tacautac.progression.client;

import com.tacautac.progression.dto.ProfilDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Fallback Resilience4j si MS1 (profil-service) est indisponible.
 * Permet à MS5 de retourner une synthèse partielle sans erreur 500.
 */
@Component
@Slf4j
public class ProfilFeignFallbackFactory implements FallbackFactory<ProfilFeignClient> {

    @Override
    public ProfilFeignClient create(Throwable cause) {
        return groupeId -> {
            log.warn("[Feign Fallback] profil-service indisponible pour groupeId={} : {}",
                    groupeId, cause.getMessage());
            return Collections.emptyList();
        };
    }
}
