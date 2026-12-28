package com.tacautac.seance.controller;

import com.tacautac.seance.entity.Enregistrement;
import com.tacautac.seance.service.EnregistrementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@Tag(name = "Enregistrements", description = "MS3 : dépôt des audios")
public class EnregistrementController {

    private final EnregistrementService enregistrementService;

    public EnregistrementController(EnregistrementService enregistrementService) {
        this.enregistrementService = enregistrementService;
    }

    @PostMapping(value = "/seances/{id}/enregistrements", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Déposer un audio dans une séance")
    public ResponseEntity<Enregistrement> deposer(@PathVariable Long id,
                                                  @RequestParam MultipartFile fichier,
                                                  @RequestParam int dureeSec) {
        Enregistrement enregistrement = enregistrementService.deposer(id, fichier, dureeSec);
        return ResponseEntity.accepted()
                .location(URI.create("/api/enregistrements/" + enregistrement.getId()))
                .body(enregistrement);
    }

    @DeleteMapping("/enregistrements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un enregistrement et son fichier audio")
    public void supprimer(@PathVariable Long id) {
        enregistrementService.supprimer(id);
    }
}