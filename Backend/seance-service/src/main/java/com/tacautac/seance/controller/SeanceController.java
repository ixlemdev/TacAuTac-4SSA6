package com.tacautac.seance.controller;

import com.tacautac.seance.dto.CreationSeanceRequest;
import com.tacautac.seance.dto.ModificationSeanceRequest;
import com.tacautac.seance.dto.SeanceDetailDto;
import com.tacautac.seance.entity.Enregistrement;
import com.tacautac.seance.entity.SeanceEntrainement;
import com.tacautac.seance.entity.StatutSeance;
import com.tacautac.seance.repository.EnregistrementRepository;
import com.tacautac.seance.repository.SeanceRepository;
import com.tacautac.seance.service.SeanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@Tag(name = "Séances", description = "MS3 : séances d'entraînement et enregistrements audio")
public class SeanceController {

    private final SeanceRepository seances;
    private final EnregistrementRepository enregistrements;
    private final SeanceService seanceService;

    public SeanceController(SeanceRepository seances, EnregistrementRepository enregistrements,
                            SeanceService seanceService) {
        this.seances = seances;
        this.enregistrements = enregistrements;
        this.seanceService = seanceService;
    }

    @PostMapping("/seances")
    @Operation(summary = "Démarrer une séance sur un sujet")
    @ApiResponse(responseCode = "201", description = "Séance créée, son adresse est dans Location")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou date dans le futur")
    @ApiResponse(responseCode = "403", description = "Pas de consentement vocal")
    @ApiResponse(responseCode = "404", description = "Profil ou sujet introuvable")
    @ApiResponse(responseCode = "409", description = "Sujet désactivé, ou séance déjà en cours sur ce sujet")
    @ApiResponse(responseCode = "502", description = "Réponse illisible de MS1 ou MS2")
    @ApiResponse(responseCode = "503", description = "MS1 ou MS2 indisponible")
    public ResponseEntity<SeanceEntrainement> demarrer(@Valid @RequestBody CreationSeanceRequest requete) {
        SeanceEntrainement seance = seanceService.demarrer(requete);
        return ResponseEntity.created(URI.create("/api/seances/" + seance.getId())).body(seance);
    }

    @GetMapping("/seances")
    @Operation(summary = "Historique des séances, avec des filtres facultatifs par apprenant, sujet et statut")
    public List<SeanceEntrainement> historique(@RequestParam(required = false) String apprenantId,
                                               @RequestParam(required = false) Long sujetId,
                                               @RequestParam(required = false) StatutSeance statut) {
        return seances.rechercher(apprenantId, sujetId, statut);
    }

    @GetMapping("/seances/{id}")
    @Operation(summary = "Une séance enrichie avec le profil et le sujet (2 appels Feign)")
    @ApiResponse(responseCode = "200", description = "Séance trouvée")
    @ApiResponse(responseCode = "404", description = "Séance, profil ou sujet introuvable")
    @ApiResponse(responseCode = "502", description = "Réponse illisible de MS1 ou MS2")
    @ApiResponse(responseCode = "503", description = "MS1 ou MS2 indisponible")
    public SeanceDetailDto consulter(@PathVariable Long id) {
        return seanceService.detail(id);
    }

    @PutMapping("/seances/{id}")
    @Operation(summary = "Modifier la date de début ou clore la séance (statut TERMINEE)")
    @ApiResponse(responseCode = "200", description = "Séance modifiée")
    @ApiResponse(responseCode = "400", description = "Date dans le futur")
    @ApiResponse(responseCode = "404", description = "Séance introuvable")
    @ApiResponse(responseCode = "409", description = "Séance déjà terminée ou changement de statut interdit")
    public SeanceEntrainement modifier(@PathVariable Long id, @RequestBody ModificationSeanceRequest requete) {
        return seanceService.modifier(id, requete);
    }

    @DeleteMapping("/seances/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une séance et ses enregistrements")
    @ApiResponse(responseCode = "204", description = "Séance supprimée")
    @ApiResponse(responseCode = "404", description = "Séance introuvable")
    public void supprimer(@PathVariable Long id) {
        seanceService.supprimer(id);
    }

    @GetMapping("/seances/{id}/enregistrements")
    @Transactional(readOnly = true)
    @Operation(summary = "Enregistrements d'une séance et leur statut d'analyse")
    public List<Enregistrement> enregistrementsDeLaSeance(@PathVariable Long id) {
        if (!seances.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Séance introuvable : " + id);
        }
        return enregistrements.findBySeance_IdOrderByDateDepotAsc(id);
    }

    @GetMapping("/enregistrements/{id}")
    @Transactional(readOnly = true)
    @Operation(summary = "Métadonnées d'un enregistrement (durée, format, statut d'analyse, score)")
    @ApiResponse(responseCode = "200", description = "Enregistrement trouvé")
    @ApiResponse(responseCode = "404", description = "Enregistrement introuvable")
    public Enregistrement enregistrement(@PathVariable Long id) {
        return enregistrements.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Enregistrement introuvable : " + id));
    }
}
