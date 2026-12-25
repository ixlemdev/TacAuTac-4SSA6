package com.tacautac.seance.controller;

import com.tacautac.seance.client.ContenuClient;
import com.tacautac.seance.dto.SujetDto;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DemoFeignController {
    private final ContenuClient contenuClient;
    public DemoFeignController(ContenuClient contenuClient) {
        this.contenuClient = contenuClient;
    }

    @GetMapping("/api/seances/demo-feign/{id}")
    public SujetDto demander(@PathVariable Long id){
        return contenuClient.trouverSujet(id);
    }
}
