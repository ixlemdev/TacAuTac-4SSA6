package com.tacautac.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.ConnectException;

/** Service arrete : repondre 503 (reessayez plus tard) plutot que 500 (erreur interne). */
@Component
public class ServiceInjoignableFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).onErrorMap(ConnectException.class,
                e -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service momentanement injoignable", e));
    }

    // en premier : il voit l'erreur seulement quand tous les essais ont echoue
    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
