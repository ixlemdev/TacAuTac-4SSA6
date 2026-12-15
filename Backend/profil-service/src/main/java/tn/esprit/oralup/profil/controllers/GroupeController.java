package tn.esprit.oralup.profil.controllers;

import tn.esprit.oralup.profil.dto.AjoutMembreRequest;
import tn.esprit.oralup.profil.dto.GroupeRequest;
import tn.esprit.oralup.profil.dto.ProfilResumeResponse;
import tn.esprit.oralup.profil.entities.Groupe;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Contrat d'API valide en seance 4 ; implementation a partir de la seance 5. */
@RestController
@RequestMapping("/api/groupes")
@Tag(name = "Groupes", description = "Groupes d'apprenants des formateurs")
public class GroupeController {

    @PostMapping
    @Operation(summary = "Creer un groupe (role FORMATEUR)")
    @ApiResponse(responseCode = "201", description = "Groupe cree")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "403", description = "Reserve aux formateurs")
    public ResponseEntity<Groupe> creer(@Valid @RequestBody GroupeRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @PostMapping("/{id}/membres")
    @Operation(summary = "Ajouter un apprenant au groupe")
    @ApiResponse(responseCode = "204", description = "Apprenant ajoute")
    @ApiResponse(responseCode = "404", description = "Groupe ou profil introuvable")
    @ApiResponse(responseCode = "409", description = "Apprenant deja membre")
    public ResponseEntity<Void> ajouterMembre(@PathVariable Long id, @Valid @RequestBody AjoutMembreRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @GetMapping("/{id}/membres")
    @Operation(summary = "Membres d'un groupe (appele par progression-service)")
    @ApiResponse(responseCode = "200", description = "Liste des membres")
    @ApiResponse(responseCode = "404", description = "Groupe introuvable")
    public ResponseEntity<List<ProfilResumeResponse>> membres(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
