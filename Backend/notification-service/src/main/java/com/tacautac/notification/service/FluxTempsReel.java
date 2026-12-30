package com.tacautac.notification.service;

import com.tacautac.notification.dto.NotificationCreee;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/** Connexions Server-Sent Events ouvertes, rangées par utilisateur. */
@Component
public class FluxTempsReel {

    private static final long DUREE_MAX = Duration.ofMinutes(30).toMillis();

    private final Map<String, List<SseEmitter>> connexions = new ConcurrentHashMap<>();

    public SseEmitter ouvrir(String utilisateurId) {
        SseEmitter connexion = new SseEmitter(DUREE_MAX);
        List<SseEmitter> siennes = connexions.computeIfAbsent(utilisateurId, id -> new CopyOnWriteArrayList<>());
        siennes.add(connexion);
        connexion.onCompletion(() -> siennes.remove(connexion));
        connexion.onTimeout(connexion::complete);
        connexion.onError(erreur -> siennes.remove(connexion));
        envoyer(connexion, SseEmitter.event().comment("connecté"));
        return connexion;
    }

    // appelée seulement quand la notification est vraiment sauvegardée en base
    @TransactionalEventListener
    public void diffuser(NotificationCreee evenement) {
        for (SseEmitter connexion : connexions.getOrDefault(evenement.destinataireId(), List.of())) {
            envoyer(connexion, SseEmitter.event().name("notification").data(evenement.notification()));
        }
    }

    // client parti : Spring ferme la connexion, et la notification reste lisible par GET /api/notifications
    private void envoyer(SseEmitter connexion, SseEmitter.SseEventBuilder contenu) {
        try {
            connexion.send(contenu);
        } catch (IOException | IllegalStateException e) {
            System.out.println("Client temps réel déconnecté");
        }
    }
}
