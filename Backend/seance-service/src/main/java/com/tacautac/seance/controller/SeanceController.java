package com.tacautac.seance.controller;

import com.tacautac.seance.dto.CreationSeanceRequest;
import com.tacautac.seance.dto.ModificationSeanceRequest;
import com.tacautac.seance.dto.SeanceDetailDto;
import com.tacautac.seance.dto.StatutRequest;
import com.tacautac.seance.entity.SeanceEntrainement;
import com.tacautac.seance.entity.StatutSeance;
import com.tacautac.seance.service.SeanceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.net.URI;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Séances", description = "MS3 : séances d'entraînement")
@ApiResponse(responseCode = "401", description = "Jeton absent, faux ou expiré")
public class SeanceController {

    private final SeanceService seanceService;

    public SeanceController(SeanceService seanceService) {
        this.seanceService = seanceService;
    }

    @PostMapping("/seances")
    @PreAuthorize("hasRole('APPRENANT')")
    @Operation(summary = "Démarrer une séance sur un sujet (APPRENANT)")
    @ApiResponse(responseCode = "201", description = "Séance créée, son adresse est dans Location")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou date dans le futur")
    @ApiResponse(responseCode = "403", description = "Pas le rôle APPRENANT, ou pas de consentement vocal")
    @ApiResponse(responseCode = "404", description = "Profil ou sujet introuvable")
    @ApiResponse(responseCode = "409", description = "Sujet désactivé, ou séance déjà en cours sur ce sujet")
    @ApiResponse(responseCode = "502", description = "Réponse illisible de MS1 ou MS2")
    @ApiResponse(responseCode = "503", description = "MS1 ou MS2 indisponible")
    public ResponseEntity<SeanceEntrainement> demarrer(@Valid @RequestBody CreationSeanceRequest requete) {
        SeanceEntrainement seance = seanceService.demarrer(requete);
        return ResponseEntity.created(URI.create("/api/seances/" + seance.getId())).body(seance);
    }

    @GetMapping("/seances")
    @Operation(summary = "Historique paginé : mes séances, celles d'un apprenant de mon groupe (FORMATEUR), ou toutes (ADMIN)")
    @ApiResponse(responseCode = "200", description = "Une page de séances, éventuellement vide")
    @ApiResponse(responseCode = "403", description = "Séances d'un apprenant qui n'est pas dans mes groupes")
    public PagedModel<SeanceEntrainement> historique(@RequestParam(required = false) String apprenantId,
                                                     @RequestParam(required = false) Long sujetId,
                                                     @RequestParam(required = false) StatutSeance statut,
                                                     @RequestParam(defaultValue = "0") @Min(0) int page,
                                                     @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(seanceService.historique(apprenantId, sujetId, statut, page, size));
    }

    @GetMapping("/seances/{id}")
    @Operation(summary = "Une séance enrichie avec le profil et le sujet (2 appels Feign)")
    @ApiResponse(responseCode = "200", description = "Séance trouvée")
    @ApiResponse(responseCode = "403", description = "La séance appartient à un autre apprenant")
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
    @ApiResponse(responseCode = "403", description = "La séance appartient à un autre apprenant")
    @ApiResponse(responseCode = "404", description = "Séance introuvable")
    @ApiResponse(responseCode = "409", description = "Séance déjà terminée ou changement de statut interdit")
    public SeanceEntrainement modifier(@PathVariable Long id, @RequestBody ModificationSeanceRequest requete) {
        return seanceService.modifier(id, requete);
    }

    @PatchMapping("/seances/{id}/statut")
    @Operation(summary = "Clore la séance : {\"statut\":\"TERMINEE\"}")
    @ApiResponse(responseCode = "200", description = "Séance close")
    @ApiResponse(responseCode = "403", description = "La séance appartient à un autre apprenant")
    @ApiResponse(responseCode = "409", description = "Changement de statut interdit")
    public SeanceEntrainement changerStatut(@PathVariable Long id, @Valid @RequestBody StatutRequest requete) {
        return seanceService.modifier(id, new ModificationSeanceRequest(null, requete.statut()));
    }

    @DeleteMapping("/seances/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une séance et ses enregistrements")
    @ApiResponse(responseCode = "204", description = "Séance supprimée")
    @ApiResponse(responseCode = "403", description = "La séance appartient à un autre apprenant")
    @ApiResponse(responseCode = "404", description = "Séance introuvable")
    public void supprimer(@PathVariable Long id) {
        seanceService.supprimer(id);
    }
}
