package com.tacautac.gateway;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Bonus de l'atelier : reponse de repli quand le circuit breaker de la route seance est ouvert
 * (ou quand l'appel a seance-service echoue). La Gateway repond tout de suite, sans solliciter le service.
 */
@RestController
public class FallbackController {

    @RequestMapping("/fallback/seance")
    public Mono<ResponseEntity<Map<String, Object>>> seanceFallback() {
        return Mono.just(ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "message", "Service seance temporairement indisponible",
                "degraded", true)));
    }
}
