package com.tacautac.seance.client;

import com.tacautac.seance.dto.SujetDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "contenu-service", fallbackFactory = ContenuClientFallback.class)
public interface ContenuClient {

    @GetMapping("/api/sujets/{id}")
    SujetDto trouverSujet(@PathVariable Long id);
}
