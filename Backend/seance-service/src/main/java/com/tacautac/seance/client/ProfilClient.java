package com.tacautac.seance.client;

import com.tacautac.seance.dto.GroupeDto;
import com.tacautac.seance.dto.ProfilDto;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "profil-service", fallbackFactory = ProfilClientFallback.class)
public interface ProfilClient {

    @GetMapping("/api/profils/{id}")
    ProfilDto trouverProfil(@PathVariable String id);

    /** Groupes de ce formateur dont cet apprenant est membre. */
    @GetMapping("/api/groupes")
    List<GroupeDto> groupesCommuns(@RequestParam String formateurId, @RequestParam String membreId);
}
