package com.tacautac.progression.client;

import com.tacautac.progression.dto.GroupeDTO;
import com.tacautac.progression.dto.ProfilDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * Client Feign synchrone vers MS1 (profil-service).
 * Protégé par Resilience4j (timeout 3 s, circuit breaker, fallback).
 */
@FeignClient(name = "profil-service", fallbackFactory = ProfilFeignFallbackFactory.class)
public interface ProfilFeignClient {

    @GetMapping("/api/groupes/{id}/membres")
    List<ProfilDTO> getGroupeMembres(@PathVariable("id") Long groupeId);

    /** Groupes d'un formateur, et contenant cet apprenant si membreId est donné. */
    @GetMapping("/api/groupes")
    List<GroupeDTO> rechercherGroupes(@RequestParam("formateurId") String formateurId,
                                      @RequestParam(value = "membreId", required = false) String membreId);
}
