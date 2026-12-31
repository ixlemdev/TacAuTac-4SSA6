package com.tacautac.contenu.controller;

import com.tacautac.contenu.dto.SujetDto;
import com.tacautac.contenu.dto.SujetRequest;
import com.tacautac.contenu.dto.SujetResumeDto;
import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.entity.TypeTache;
import com.tacautac.contenu.securite.Utilisateur;
import com.tacautac.contenu.service.SujetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sujets")
@Tag(name = "Sujets", description = "MS2 : banque de sujets d'oral")
public class SujetController {

    private final SujetService sujetService;

    public SujetController(SujetService sujetService) {
        this.sujetService = sujetService;
    }

    @GetMapping
    @Operation(summary = "Rechercher des sujets actifs, avec des filtres facultatifs")
    @ApiResponse(responseCode = "200", description = "Une page de sujets, éventuellement vide")
    @ApiResponse(responseCode = "400", description = "Filtre invalide")
    public PagedModel<SujetResumeDto> rechercher(@RequestParam(required = false) Langue langue,
                                                 @RequestParam(required = false) NiveauCecrl niveau,
                                                 @RequestParam(required = false) TypeTache type,
                                                 @RequestParam(required = false) String certification,
                                                 @RequestParam(defaultValue = "0") @Min(0) int page,
                                                 @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return new PagedModel<>(sujetService.rechercher(langue, niveau, type, certification, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un sujet et de ses relances, même archivé")
    @ApiResponse(responseCode = "200", description = "Sujet trouvé")
    @ApiResponse(responseCode = "404", description = "Sujet introuvable")
    public SujetDto consulter(@PathVariable Long id) {
        return sujetService.consulter(id);
    }

    @GetMapping("/tirage")
    @Operation(summary = "Tirer au sort un sujet actif (appelé par MS4)")
    @ApiResponse(responseCode = "200", description = "Sujet tiré, avec ses relances")
    @ApiResponse(responseCode = "400", description = "Langue ou niveau absent ou invalide")
    @ApiResponse(responseCode = "404", description = "Aucun sujet actif pour ces critères")
    public SujetDto tirer(@RequestParam Langue langue, @RequestParam NiveauCecrl niveau,
                          @RequestParam(required = false) String certification) {
        return sujetService.tirer(langue, niveau, certification);
    }

    @PostMapping
    @Operation(summary = "Créer un sujet avec ses relances (FORMATEUR)")
    @ApiResponse(responseCode = "201", description = "Sujet créé, son adresse est dans Location")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Rôle insuffisant")
    public ResponseEntity<SujetDto> creer(@Valid @RequestBody SujetRequest demande, Authentication utilisateur) {
        SujetDto sujet = sujetService.creer(demande, Utilisateur.depuis(utilisateur));
        return ResponseEntity.created(URI.create("/api/sujets/" + sujet.id())).body(sujet);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un sujet et remplacer ses relances (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "200", description = "Sujet modifié")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Sujet introuvable")
    public SujetDto modifier(@PathVariable Long id, @Valid @RequestBody SujetRequest demande,
                             Authentication utilisateur) {
        return sujetService.modifier(id, demande, Utilisateur.depuis(utilisateur));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Archiver un sujet, actif = false (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "204", description = "Sujet archivé")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Sujet introuvable")
    public void archiver(@PathVariable Long id, Authentication utilisateur) {
        sujetService.archiver(id, Utilisateur.depuis(utilisateur));
    }
}
