package com.tacautac.seance.controller;

import com.tacautac.seance.dto.AudioDto;
import com.tacautac.seance.entity.Enregistrement;
import com.tacautac.seance.service.EnregistrementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.net.URI;
import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
@Tag(name = "Enregistrements", description = "MS3 : dépôt et réécoute des audios")
@ApiResponse(responseCode = "401", description = "Jeton absent, faux ou expiré")
@ApiResponse(responseCode = "403", description = "Mauvais rôle, ou séance d'un autre apprenant")
@ApiResponse(responseCode = "404", description = "Séance ou enregistrement introuvable")
public class EnregistrementController {

    private final EnregistrementService enregistrementService;

    public EnregistrementController(EnregistrementService enregistrementService) {
        this.enregistrementService = enregistrementService;
    }

    @PostMapping(value = "/seances/{id}/enregistrements", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('APPRENANT')")
    @Operation(summary = "Déposer un audio dans une séance (APPRENANT)")
    @ApiResponse(responseCode = "202", description = "Audio reçu, l'analyse se fera plus tard")
    @ApiResponse(responseCode = "400", description = "Audio vide ou durée hors limites")
    @ApiResponse(responseCode = "409", description = "Séance terminée")
    @ApiResponse(responseCode = "415", description = "Format audio refusé")
    public ResponseEntity<Enregistrement> deposer(@PathVariable Long id,
                                                  @RequestParam MultipartFile fichier,
                                                  @RequestParam int dureeSec) {
        Enregistrement enregistrement = enregistrementService.deposer(id, fichier, dureeSec);
        return ResponseEntity.accepted()
                .location(URI.create("/api/enregistrements/" + enregistrement.getId()))
                .body(enregistrement);
    }

    @GetMapping("/seances/{id}/enregistrements")
    @Operation(summary = "Enregistrements d'une séance et leur statut d'analyse")
    @ApiResponse(responseCode = "200", description = "Liste, éventuellement vide")
    public List<Enregistrement> lister(@PathVariable Long id) {
        return enregistrementService.lister(id);
    }

    @GetMapping("/enregistrements/{id}")
    @Operation(summary = "Métadonnées d'un enregistrement (durée, format, statut d'analyse, score)")
    @ApiResponse(responseCode = "200", description = "Enregistrement trouvé")
    public Enregistrement consulter(@PathVariable Long id) {
        return enregistrementService.consulter(id);
    }

    @GetMapping("/enregistrements/{id}/audio")
    @Operation(summary = "Réécouter l'audio (l'apprenant, son formateur, ou MS-IA pour l'analyser)")
    @ApiResponse(responseCode = "200", description = "Le fichier audio")
    public ResponseEntity<Resource> audio(@PathVariable Long id) {
        AudioDto audio = enregistrementService.audio(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(audio.typeMime())).body(audio.fichier());
    }

    @DeleteMapping("/enregistrements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un enregistrement et son fichier audio")
    @ApiResponse(responseCode = "204", description = "Enregistrement supprimé")
    public void supprimer(@PathVariable Long id) {
        enregistrementService.supprimer(id);
    }
}
