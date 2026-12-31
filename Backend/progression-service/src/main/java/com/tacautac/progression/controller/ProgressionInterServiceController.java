package com.tacautac.progression.controller;

import com.tacautac.progression.domain.enums.Langue;
import com.tacautac.progression.dto.NiveauProgressionResponse;
import com.tacautac.progression.service.ProgressionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Appelé par MS1, hors Gateway. */
@RestController
@RequestMapping("/api/progressions")
@RequiredArgsConstructor
@Tag(name = "Inter-services (MS1 → MS5)", description = "Contrat synchrone OpenFeign appelé par profil-service")
public class ProgressionInterServiceController {

    private final ProgressionService progressionService;

    @GetMapping("/{apprenantId}/niveau")
    @PreAuthorize("hasAnyRole('FORMATEUR', 'ADMIN', 'SERVICE') or #apprenantId == authentication.name")
    @Operation(summary = "Récupérer le niveau CECRL estimé d'un apprenant pour une langue (MS1)")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Niveau estimé retourné"),
            @ApiResponse(responseCode = "404", description = "Aucun niveau connu pour cet apprenant et cette langue")
    })
    public ResponseEntity<NiveauProgressionResponse> getNiveau(
            @PathVariable String apprenantId,
            @RequestParam Langue langue) {
        return ResponseEntity.ok(progressionService.getNiveauPourLangue(apprenantId, langue));
    }
}
