package com.tacautac.examen;

import com.tacautac.examen.enums.*;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@FeignClient(name="contenu-service", url="${contenu.url:}")
interface Catalogue {
    @GetMapping("/api/sujets/{id}")
    Map<String,Object> lire(@PathVariable Long id, @RequestHeader("Authorization") String bearer);

    @GetMapping("/api/sujets/tirage")
    Map<String,Object> tirer(@RequestParam Langue langue, @RequestParam NiveauCecrl niveau,
        @RequestParam String certification, @RequestHeader("Authorization") String bearer);
}

@FeignClient(name="profil-service", url="${profil.url:}")
interface Profils {
    record Profil(String certificationVisee, Langue langueCible) {}
    @GetMapping("/api/profils/{id}")
    Profil lire(@PathVariable String id, @RequestHeader("Authorization") String bearer);
}
