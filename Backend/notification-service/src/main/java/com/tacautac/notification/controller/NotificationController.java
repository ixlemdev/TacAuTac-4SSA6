package com.tacautac.notification.controller;

import com.tacautac.notification.dto.LectureRequest;
import com.tacautac.notification.dto.NotificationDto;
import com.tacautac.notification.dto.NotificationRequest;
import com.tacautac.notification.service.FluxTempsReel;
import com.tacautac.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Principal : l'utilisateur du jeton. getName() renvoie son sub Keycloak. */
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "MS6 : notifications de l'utilisateur connecté")
public class NotificationController {

    private final NotificationService notificationService;
    private final FluxTempsReel fluxTempsReel;

    public NotificationController(NotificationService notificationService, FluxTempsReel fluxTempsReel) {
        this.notificationService = notificationService;
        this.fluxTempsReel = fluxTempsReel;
    }

    @GetMapping
    @Operation(summary = "Mes notifications, les plus récentes d'abord (20 par page)")
    public List<NotificationDto> lister(Principal utilisateur,
                                        @RequestParam(required = false) Boolean lue,
                                        @RequestParam(defaultValue = "0") int page) {
        return notificationService.lister(utilisateur.getName(), lue, page);
    }

    @PostMapping
    @Operation(summary = "Envoyer un message à un utilisateur (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Notification créée")
    @ApiResponse(responseCode = "400", description = "Champ absent ou trop long")
    @ApiResponse(responseCode = "403", description = "Réservé aux administrateurs")
    @ApiResponse(responseCode = "409", description = "L'utilisateur a désactivé ce type")
    public ResponseEntity<NotificationDto> envoyer(@Valid @RequestBody NotificationRequest demande) {
        NotificationDto notification = notificationService.envoyerMessage(demande);
        return ResponseEntity.created(URI.create("/api/notifications/" + notification.id())).body(notification);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Une de mes notifications")
    @ApiResponse(responseCode = "200", description = "La notification")
    @ApiResponse(responseCode = "403", description = "Notification d'un autre utilisateur")
    @ApiResponse(responseCode = "404", description = "Notification introuvable")
    public NotificationDto consulter(@PathVariable Long id, Principal utilisateur) {
        return notificationService.consulter(id, utilisateur.getName());
    }

    @GetMapping("/compteur")
    @Operation(summary = "Nombre de notifications non lues")
    public Map<String, Long> compteur(Principal utilisateur) {
        return Map.of("nonLues", notificationService.compterNonLues(utilisateur.getName()));
    }

    @GetMapping(value = "/flux", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Flux temps réel (Server-Sent Events)")
    public SseEmitter flux(Principal utilisateur) {
        return fluxTempsReel.ouvrir(utilisateur.getName());
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Marquer une notification comme lue")
    @ApiResponse(responseCode = "200", description = "Notification lue")
    @ApiResponse(responseCode = "403", description = "Notification d'un autre utilisateur")
    @ApiResponse(responseCode = "404", description = "Notification introuvable")
    public NotificationDto marquerLue(@PathVariable Long id, Principal utilisateur,
                                      @Valid @RequestBody LectureRequest requete) {
        return notificationService.marquerLue(id, utilisateur.getName());
    }

    @PatchMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Tout marquer comme lu")
    public void toutMarquerLu(Principal utilisateur,
                              @Valid @RequestBody LectureRequest requete) {
        notificationService.toutMarquerLu(utilisateur.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une notification")
    @ApiResponse(responseCode = "204", description = "Notification supprimée")
    @ApiResponse(responseCode = "403", description = "Notification d'un autre utilisateur")
    @ApiResponse(responseCode = "404", description = "Notification introuvable")
    public void supprimer(@PathVariable Long id, Principal utilisateur) {
        notificationService.supprimer(id, utilisateur.getName());
    }
}
