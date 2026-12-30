package com.tacautac.contenu.controller;

import com.tacautac.contenu.dto.ExerciceDto;
import com.tacautac.contenu.dto.ExerciceRequest;
import com.tacautac.contenu.dto.ModuleDto;
import com.tacautac.contenu.dto.ModuleRequest;
import com.tacautac.contenu.dto.ParcoursDto;
import com.tacautac.contenu.dto.ParcoursRequest;
import com.tacautac.contenu.dto.ParcoursResumeDto;
import com.tacautac.contenu.entity.Critere;
import com.tacautac.contenu.entity.Langue;
import com.tacautac.contenu.entity.NiveauCecrl;
import com.tacautac.contenu.securite.Utilisateur;
import com.tacautac.contenu.service.ParcoursService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Parcours", description = "MS2 : parcours, modules et exercices")
public class ParcoursController {

    private final ParcoursService parcoursService;

    public ParcoursController(ParcoursService parcoursService) {
        this.parcoursService = parcoursService;
    }

    @PostMapping("/parcours")
    @Operation(summary = "Créer un parcours (FORMATEUR)")
    @ApiResponse(responseCode = "201", description = "Parcours créé, son adresse est dans Location")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Rôle insuffisant")
    public ResponseEntity<ParcoursDto> creer(@Valid @RequestBody ParcoursRequest demande,
                                             Authentication utilisateur) {
        ParcoursDto parcours = parcoursService.creer(demande, Utilisateur.depuis(utilisateur));
        return ResponseEntity.created(URI.create("/api/parcours/" + parcours.id())).body(parcours);
    }

    @GetMapping("/parcours")
    @Operation(summary = "Lister les parcours, avec des filtres facultatifs")
    @ApiResponse(responseCode = "200", description = "Liste, éventuellement vide")
    @ApiResponse(responseCode = "400", description = "Filtre invalide")
    public List<ParcoursResumeDto> lister(@RequestParam(required = false) Langue langue,
                                          @RequestParam(required = false) NiveauCecrl niveauCible) {
        return parcoursService.lister(langue, niveauCible);
    }

    @GetMapping("/parcours/{id}")
    @Operation(summary = "Un parcours avec ses modules et ses exercices")
    @ApiResponse(responseCode = "200", description = "Parcours trouvé")
    @ApiResponse(responseCode = "404", description = "Parcours introuvable")
    public ParcoursDto consulter(@PathVariable Long id) {
        return parcoursService.consulter(id);
    }

    @PutMapping("/parcours/{id}")
    @Operation(summary = "Modifier un parcours, sans toucher à ses modules (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "200", description = "Parcours modifié")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Parcours introuvable")
    public ParcoursDto modifier(@PathVariable Long id, @Valid @RequestBody ParcoursRequest demande, Authentication utilisateur) {
        return parcoursService.modifier(id, demande, Utilisateur.depuis(utilisateur));
    }

    @DeleteMapping("/parcours/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un parcours, ses modules et ses exercices (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "204", description = "Parcours supprimé")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Parcours introuvable")
    public void supprimer(@PathVariable Long id, Authentication utilisateur) {
        parcoursService.supprimer(id, Utilisateur.depuis(utilisateur));
    }

    @PostMapping("/parcours/{id}/modules")
    @Operation(summary = "Ajouter un module (FORMATEUR auteur)")
    @ApiResponse(responseCode = "201", description = "Module ajouté")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Pas l'auteur du parcours")
    @ApiResponse(responseCode = "404", description = "Parcours introuvable")
    public ResponseEntity<ModuleDto> ajouterModule(@PathVariable Long id, @Valid @RequestBody ModuleRequest demande,
                                                   Authentication utilisateur) {
        ModuleDto module = parcoursService.ajouterModule(id, demande, Utilisateur.depuis(utilisateur));
        return ResponseEntity.created(URI.create("/api/modules/" + module.id())).body(module);
    }

    @GetMapping("/modules/{id}")
    @Operation(summary = "Un module avec ses exercices")
    @ApiResponse(responseCode = "200", description = "Module trouvé")
    @ApiResponse(responseCode = "404", description = "Module introuvable")
    public ModuleDto consulterModule(@PathVariable Long id) {
        return parcoursService.consulterModule(id);
    }

    @PutMapping("/modules/{id}")
    @Operation(summary = "Modifier le titre ou la position d'un module (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "200", description = "Module modifié")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Module introuvable")
    public ModuleDto modifierModule(@PathVariable Long id, @Valid @RequestBody ModuleRequest demande, Authentication utilisateur) {
        return parcoursService.modifierModule(id, demande, Utilisateur.depuis(utilisateur));
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un module et ses exercices (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "204", description = "Module supprimé")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Module introuvable")
    public void supprimerModule(@PathVariable Long id, Authentication utilisateur) {
        parcoursService.supprimerModule(id, Utilisateur.depuis(utilisateur));
    }

    @PostMapping("/modules/{id}/exercices")
    @Operation(summary = "Ajouter un exercice sur un sujet actif (FORMATEUR auteur)")
    @ApiResponse(responseCode = "201", description = "Exercice ajouté")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide, ou sujet archivé")
    @ApiResponse(responseCode = "403", description = "Pas l'auteur du parcours")
    @ApiResponse(responseCode = "404", description = "Module ou sujet introuvable")
    public ResponseEntity<ExerciceDto> ajouterExercice(@PathVariable Long id,
                                                       @Valid @RequestBody ExerciceRequest demande,
                                                       Authentication utilisateur) {
        ExerciceDto exercice = parcoursService.ajouterExercice(id, demande, Utilisateur.depuis(utilisateur));
        return ResponseEntity.created(URI.create("/api/exercices/" + exercice.id())).body(exercice);
    }

    @GetMapping("/exercices/{id}")
    @Operation(summary = "Un exercice et son sujet")
    @ApiResponse(responseCode = "200", description = "Exercice trouvé")
    @ApiResponse(responseCode = "404", description = "Exercice introuvable")
    public ExerciceDto consulterExercice(@PathVariable Long id) {
        return parcoursService.consulterExercice(id);
    }

    @PutMapping("/exercices/{id}")
    @Operation(summary = "Modifier un exercice (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "200", description = "Exercice modifié")
    @ApiResponse(responseCode = "400", description = "Champ manquant ou invalide, ou nouveau sujet archivé")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Exercice ou sujet introuvable")
    public ExerciceDto modifierExercice(@PathVariable Long id, @Valid @RequestBody ExerciceRequest demande, Authentication utilisateur) {
        return parcoursService.modifierExercice(id, demande, Utilisateur.depuis(utilisateur));
    }

    @DeleteMapping("/exercices/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un exercice (FORMATEUR auteur, ADMIN)")
    @ApiResponse(responseCode = "204", description = "Exercice supprimé")
    @ApiResponse(responseCode = "403", description = "Ni auteur ni ADMIN")
    @ApiResponse(responseCode = "404", description = "Exercice introuvable")
    public void supprimerExercice(@PathVariable Long id, Authentication utilisateur) {
        parcoursService.supprimerExercice(id, Utilisateur.depuis(utilisateur));
    }

    @GetMapping("/exercices/recommandes")
    @Operation(summary = "Exercices qui travaillent un critère, au niveau demandé")
    @ApiResponse(responseCode = "200", description = "Liste, éventuellement vide")
    @ApiResponse(responseCode = "400", description = "Critère ou niveau absent ou invalide")
    public List<ExerciceDto> recommander(@RequestParam Critere critere, @RequestParam NiveauCecrl niveau) {
        return parcoursService.recommander(critere, niveau);
    }
}
