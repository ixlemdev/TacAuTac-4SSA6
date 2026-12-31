package com.tacautac.gateway.config;

import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

@Configuration
public class CorsConfig {

    // avant la securite : le preflight OPTIONS n'a pas de jeton
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration regles = new CorsConfiguration();
        regles.setAllowedOrigins(List.of("http://localhost:4200"));
        regles.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        regles.setAllowedHeaders(List.of("*"));
        // le Front lit l'adresse de la ressource creee
        regles.setExposedHeaders(List.of("Location"));
        regles.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", regles);
        return new CorsWebFilter(source);
    }
}
