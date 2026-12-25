package com.tacautac.contenu.controller;

import com.tacautac.contenu.entity.Sujet;
import com.tacautac.contenu.repository.SujetRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;



@RestController
@RequestMapping("/api/sujets")
@Tag(name="Sujets", description= "MS2: Sujets d'oral ")
public class SujetController {

    private final SujetRepository sujets;

    public SujetController(SujetRepository sujets) {
        this.sujets = sujets;
    }
    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un sujet, même archivé")
    public Sujet consulter(@PathVariable Long id){
        return this.sujets.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sujet Introuvable: " + id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Archiver un sujet (actif = false)")
    public void archiver(@PathVariable Long id) {
        Sujet sujet =  consulter(id);
        sujet.archiver();
        sujets.save(sujet);
    }
}
