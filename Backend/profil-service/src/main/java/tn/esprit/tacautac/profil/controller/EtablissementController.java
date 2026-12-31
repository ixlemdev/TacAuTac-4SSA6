package tn.esprit.tacautac.profil.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.tacautac.profil.dto.EtablissementRequest;
import tn.esprit.tacautac.profil.dto.EtablissementResponse;
import tn.esprit.tacautac.profil.dto.GroupeResponse;
import tn.esprit.tacautac.profil.service.IGroupeService;

import java.util.List;

@Tag(name = "Etablissements")
@RestController
@RequestMapping("/api/etablissements")
@RequiredArgsConstructor
public class EtablissementController {

    private final IGroupeService groupeService;

    @Operation(summary = "Créer un établissement")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EtablissementResponse creer(@Valid @RequestBody EtablissementRequest requete) {
        return groupeService.creerEtablissement(requete);
    }

    @Operation(summary = "Lister les établissements (FORMATEUR, ADMIN)")
    @GetMapping
    public List<EtablissementResponse> lister() {
        return groupeService.listerEtablissements();
    }

    @Operation(summary = "Groupes d'un établissement")
    @GetMapping("/{id}/groupes")
    public List<GroupeResponse> groupes(@PathVariable Long id) {
        return groupeService.groupesEtablissement(id);
    }
}
