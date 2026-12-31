package com.tacautac.notification.controller;

import com.tacautac.notification.dto.PreferenceDto;
import com.tacautac.notification.dto.RappelDto;
import com.tacautac.notification.dto.RappelRequest;
import com.tacautac.notification.service.PreferenceService;
import com.tacautac.notification.service.RappelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Préférences et rappel", description = "MS6 : canaux, types reçus et rappel d'entraînement")
public class PreferenceController {

    private final PreferenceService preferenceService;
    private final RappelService rappelService;

    public PreferenceController(PreferenceService preferenceService, RappelService rappelService) {
        this.preferenceService = preferenceService;
        this.rappelService = rappelService;
    }

    @GetMapping("/preferences")
    @Operation(summary = "Mes préférences")
    public PreferenceDto preferences(Principal utilisateur) {
        return PreferenceDto.depuis(preferenceService.trouver(utilisateur.getName()));
    }

    @PutMapping("/preferences")
    @Operation(summary = "Choisir les canaux et les types de notifications reçus")
    public PreferenceDto modifierPreferences(Principal utilisateur,
                                             @Valid @RequestBody PreferenceDto demande) {
        return preferenceService.modifier(utilisateur.getName(), demande);
    }

    @GetMapping("/rappel")
    @Operation(summary = "Mon rappel d'entraînement")
    @ApiResponse(responseCode = "404", description = "Aucun rappel programmé")
    public RappelDto rappel(Principal utilisateur) {
        return rappelService.consulter(utilisateur.getName());
    }

    @PutMapping("/rappel")
    @Operation(summary = "Créer ou modifier mon rappel")
    @ApiResponse(responseCode = "400", description = "Aucun jour, ou heure invalide")
    public RappelDto reglerRappel(Principal utilisateur,
                                  @Valid @RequestBody RappelRequest demande) {
        return rappelService.regler(utilisateur.getName(), demande);
    }

    @DeleteMapping("/rappel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer mon rappel")
    @ApiResponse(responseCode = "204", description = "Rappel supprimé")
    @ApiResponse(responseCode = "404", description = "Aucun rappel programmé")
    public void supprimerRappel(Principal utilisateur) {
        rappelService.supprimer(utilisateur.getName());
    }
}
