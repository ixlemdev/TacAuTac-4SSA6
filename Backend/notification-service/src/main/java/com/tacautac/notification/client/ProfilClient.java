package com.tacautac.notification.client;

import com.tacautac.notification.dto.GroupeDto;
import com.tacautac.notification.dto.ProfilDto;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/** Appels synchrones à MS1, trouvé dans Eureka par son nom. */
@FeignClient(name = "profil-service", fallbackFactory = ProfilClientFallback.class)
public interface ProfilClient {

    @GetMapping("/api/profils/{id}")
    ProfilDto trouverProfil(@PathVariable("id") String id);

    @GetMapping("/api/groupes")
    List<GroupeDto> groupesDuMembre(@RequestParam("membreId") String membreId);
}
