package tn.esprit.tacautac.profil.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.tacautac.profil.dto.*;
import tn.esprit.tacautac.profil.service.IGroupeService;

import java.util.List;

@Tag(name = "Groupes")
@RestController
@RequestMapping("/api/groupes")
@RequiredArgsConstructor
public class GroupeController {

    private final IGroupeService groupeService;

    @Operation(summary = "Créer un groupe")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public GroupeResponse creer(@Valid @RequestBody GroupeRequest requete) {
        return groupeService.creerGroupe(requete);
    }

    @Operation(summary = "Rechercher des groupes par formateur et/ou par membre")
    @GetMapping
    public List<GroupeResponse> rechercher(@RequestParam(required = false) String formateurId,
                                           @RequestParam(required = false) String membreId) {
        return groupeService.rechercher(formateurId, membreId);
    }

    @Operation(summary = "Membres d'un groupe")
    @GetMapping("/{id}/membres")
    public List<MembreResponse> membres(@PathVariable Long id) {
        return groupeService.membres(id);
    }

    @Operation(summary = "Ajouter un apprenant au groupe")
    @PostMapping("/{id}/membres")
    @ResponseStatus(HttpStatus.CREATED)
    public GroupeResponse ajouterMembre(@PathVariable Long id, @Valid @RequestBody AjoutMembreRequest requete) {
        return groupeService.ajouterMembre(id, requete);
    }

    @Operation(summary = "Retirer un apprenant du groupe")
    @DeleteMapping("/{id}/membres/{profilId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirerMembre(@PathVariable Long id, @PathVariable String profilId) {
        groupeService.retirerMembre(id, profilId);
    }
}
