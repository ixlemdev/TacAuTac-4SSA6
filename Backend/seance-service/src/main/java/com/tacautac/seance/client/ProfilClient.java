package com.tacautac.seance.client;

import com.tacautac.seance.dto.ProfilDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "profil-service", fallbackFactory = ProfilClientFallback.class)
public interface ProfilClient {

    @GetMapping("/api/profils/{id}")
    ProfilDto trouverProfil(@PathVariable String id);
}
