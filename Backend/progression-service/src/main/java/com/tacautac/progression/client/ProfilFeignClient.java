package com.tacautac.progression.client;

import com.tacautac.progression.dto.GroupeDTO;
import com.tacautac.progression.dto.ProfilDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "profil-service", fallbackFactory = ProfilFeignFallbackFactory.class)
public interface ProfilFeignClient {

    @GetMapping("/api/groupes/{id}/membres")
    List<ProfilDTO> getGroupeMembres(@PathVariable("id") Long groupeId);

    /** membreId facultatif */
    @GetMapping("/api/groupes")
    List<GroupeDTO> rechercherGroupes(@RequestParam("formateurId") String formateurId,
                                      @RequestParam(value = "membreId", required = false) String membreId);
}
