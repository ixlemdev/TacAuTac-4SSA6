package com.tacautac.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
@EnableDiscoveryClient
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    /**
     * Partie 2, methode 1 : routes statiques definies en Java.
     * Chaque route = un id + un predicate (le chemin de l'URL) + l'uri du microservice, ecrite en dur.
     */
    @Bean
    public RouteLocator gatewayRoutes(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("seance", r -> r.path("/api/seances/**", "/api/enregistrements/**")
                        .uri("http://localhost:8083"))
                .route("analyse", r -> r.path("/api/analyses/**")
                        .uri("http://localhost:8087"))
                .build();
    }

}
