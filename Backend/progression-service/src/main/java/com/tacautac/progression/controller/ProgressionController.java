package com.tacautac.progression.controller;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.domain.enums.NiveauCecrl;
import com.tacautac.progression.dto.*;
import com.tacautac.progression.service.AccesService;
import com.tacautac.progression.service.ProgressionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrôleur REST de MS5 (progression-service).
 * Contrat conforme au Dossier_Technique_TacAuTac.docx (section 4.6).
 */
@RestController
@RequestMapping("/api/progression")
@RequiredArgsConstructor
@Tag(name = "Progression (MS5)", description = "Historique des scores, niveau CECRL estimé et alertes formateur")
public class ProgressionController {

    private final ProgressionService progressionService;
    private final AccesService acces;

    @GetMapping("/apprenants/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN') or #id == authentication.name")
    @Operation(summary = "Niveau estimé, écart avec la cible et moyennes par critère")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Suivi trouvé"),
            @ApiResponse(responseCode = "403", description = "Accès refusé"),
            @ApiResponse(responseCode = "404", description = "Aucune activité pour cet apprenant")
    })
    public ResponseEntity<SuiviApprenantDTO> getSuivi(
            @PathVariable String id,
            @RequestParam(required = false) Langue langue) {
        acces.verifierApprenant(id);
        return ResponseEntity.ok(progressionService.getSuivi(id, langue));
    }

    @PostMapping("/apprenants/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN', 'SERVICE') or #id == authentication.name")
    @Operation(summary = "Initialiser ou récupérer le suivi d'un apprenant")
    public ResponseEntity<SuiviApprenantDTO> getSuiviOuCreer(
            @PathVariable String id,
            @RequestParam(defaultValue = "FR") Langue langue,
            @RequestParam(defaultValue = "B2") NiveauCecrl niveauCible) {
        return ResponseEntity.ok(progressionService.getSuiviOuCreer(id, langue, niveauCible));
    }

    @GetMapping("/apprenants/{id}/historique")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN') or #id == authentication.name")
    @Operation(summary = "Courbe d'un critère sur une période (du / au)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Historique retourné"),
            @ApiResponse(responseCode = "403", description = "Accès refusé"),
            @ApiResponse(responseCode = "404", description = "Aucune activité pour cet apprenant")
    })
    public ResponseEntity<List<HistoriqueScoreDTO>> getHistorique(
            @PathVariable String id,
            @RequestParam(required = false) String critere,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate du,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate au) {
        acces.verifierApprenant(id);
        return ResponseEntity.ok(progressionService.getHistorique(id, critere, du, au));
    }

    @GetMapping("/apprenants/{id}/alertes")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN') or #id == authentication.name")
    @Operation(summary = "Alertes d'un apprenant")
    public ResponseEntity<List<AlerteDTO>> getAlertesApprenant(
            @PathVariable String id,
            @RequestParam(defaultValue = "false") boolean traitee) {
        acces.verifierApprenant(id);
        return ResponseEntity.ok(progressionService.getAlertesApprenant(id, traitee));
    }

    @GetMapping("/groupes/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @Operation(summary = "Synthèse d'un groupe : niveau et tendance de chaque membre")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Synthèse complète ou partielle si MS1 indisponible"),
            @ApiResponse(responseCode = "403", description = "Accès refusé"),
            @ApiResponse(responseCode = "404", description = "Groupe introuvable")
    })
    public ResponseEntity<GroupeSyntheseDTO> getSyntheseGroupe(@PathVariable Long id) {
        acces.verifierGroupe(id);
        return ResponseEntity.ok(progressionService.getSyntheseGroupe(id));
    }

    @GetMapping("/groupes/{id}/alertes")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @Operation(summary = "Alertes des membres d'un groupe (non traitées par défaut)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des alertes du groupe"),
            @ApiResponse(responseCode = "403", description = "Accès refusé"),
            @ApiResponse(responseCode = "404", description = "Groupe introuvable")
    })
    public ResponseEntity<List<AlerteDTO>> getAlertesGroupe(
            @PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean traitee) {
        acces.verifierGroupe(id);
        return ResponseEntity.ok(progressionService.getAlertesGroupe(id, traitee));
    }

    @PatchMapping("/alertes/{id}")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN')")
    @Operation(summary = "Marquer une alerte traitée ({'traitee': true})")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Alerte mise à jour"),
            @ApiResponse(responseCode = "400", description = "Requête invalide"),
            @ApiResponse(responseCode = "403", description = "Accès refusé"),
            @ApiResponse(responseCode = "404", description = "Alerte introuvable")
    })
    public ResponseEntity<AlerteDTO> traiterAlerte(
            @PathVariable Long id,
            @RequestBody(required = false) TraitementAlerteRequest body) {
        Boolean traitee = body != null ? body.getTraitee() : Boolean.TRUE;
        acces.verifierAlerte(id);
        return ResponseEntity.ok(progressionService.traiterAlerte(id, traitee));
    }
}
