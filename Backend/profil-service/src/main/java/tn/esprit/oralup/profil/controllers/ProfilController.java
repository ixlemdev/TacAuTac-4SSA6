package tn.esprit.oralup.profil.controllers;

import tn.esprit.oralup.profil.dto.ConsentementRequest;
import tn.esprit.oralup.profil.dto.ProfilRequest;
import tn.esprit.oralup.profil.dto.ProfilResumeResponse;
import tn.esprit.oralup.profil.entities.Profil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Contrat d'API valide en seance 4.
 * La logique metier sera implementee a partir de la seance 5 :
 * chaque methode renvoie 501 Not Implemented en attendant.
 */
@RestController
@RequestMapping("/api/profils")
@Tag(name = "Profils", description = "Profils apprenants / formateurs / admins")
public class ProfilController {

    @PostMapping
    @Operation(summary = "Creer le profil au premier login")
    @ApiResponse(responseCode = "201", description = "Profil cree")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "409", description = "Profil deja existant (email ou keycloakId)")
    public ResponseEntity<Profil> creer(@Valid @RequestBody ProfilRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @GetMapping("/me")
    @Operation(summary = "Profil de l'utilisateur connecte (claim sub du JWT)")
    @ApiResponse(responseCode = "200", description = "Profil trouve")
    @ApiResponse(responseCode = "401", description = "Token absent ou invalide")
    public ResponseEntity<Profil> monProfil() {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un profil (resume pour les appels OpenFeign)")
    @ApiResponse(responseCode = "200", description = "Profil trouve")
    @ApiResponse(responseCode = "404", description = "Profil introuvable")
    public ResponseEntity<ProfilResumeResponse> consulter(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier langue, niveau cible, certification visee")
    @ApiResponse(responseCode = "200", description = "Profil modifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "404", description = "Profil introuvable")
    public ResponseEntity<Profil> modifier(@PathVariable Long id, @Valid @RequestBody ProfilRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }

    @PatchMapping("/{id}/consentement")
    @Operation(summary = "Donner ou retirer le consentement vocal")
    @ApiResponse(responseCode = "204", description = "Consentement mis a jour")
    @ApiResponse(responseCode = "404", description = "Profil introuvable")
    public ResponseEntity<Void> consentement(@PathVariable Long id, @Valid @RequestBody ConsentementRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).build();
    }
}
