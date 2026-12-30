package tn.esprit.tacautac.profil.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.tacautac.profil.dto.*;
import tn.esprit.tacautac.profil.entity.RoleMetier;
import tn.esprit.tacautac.profil.service.IProfilService;

import java.net.URI;
import java.util.List;

@Tag(name = "Profils")
@RestController
@RequestMapping("/api/profils")
@RequiredArgsConstructor
public class ProfilController {

    private final IProfilService profilService;

    @Operation(summary = "Créer son profil à la première connexion")
    @PostMapping
    public ResponseEntity<ProfilResponse> creer(@Valid @RequestBody ProfilCreationRequest requete) {
        ProfilResponse cree = profilService.creer(requete);
        return ResponseEntity.created(URI.create("/api/profils/" + cree.id())).body(cree);
    }

    @Operation(summary = "Profil de l'utilisateur connecté")
    @GetMapping("/me")
    public ProfilResponse moi() {
        return profilService.moi();
    }

    @Operation(summary = "Lister les profils, tous ou par rôle (FORMATEUR, ADMIN)")
    @GetMapping
    public List<ProfilResponse> lister(@RequestParam(required = false) RoleMetier role) {
        return profilService.lister(role);
    }

    @Operation(summary = "Consulter un profil")
    @GetMapping("/{id}")
    public ProfilResponse consulter(@PathVariable String id) {
        return profilService.consulter(id);
    }

    @Operation(summary = "Modifier langue, niveau cible, certification")
    @PutMapping("/{id}")
    public ProfilResponse modifier(@PathVariable String id, @Valid @RequestBody ProfilModificationRequest requete) {
        return profilService.modifier(id, requete);
    }

    @Operation(summary = "Donner ou retirer le consentement vocal")
    @PatchMapping("/{id}/consentement")
    public ProfilResponse consentement(@PathVariable String id, @Valid @RequestBody ConsentementRequest requete) {
        return profilService.changerConsentement(id, requete);
    }
}
