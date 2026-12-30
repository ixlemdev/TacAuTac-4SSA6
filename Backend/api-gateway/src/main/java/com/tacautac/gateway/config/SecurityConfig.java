package com.tacautac.gateway.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

/**
 * Atelier Keycloak : la Gateway verifie le jeton JWT, puis le transmet au microservice (en-tete Authorization).
 * Profil "dev" : aucun jeton demande, pour travailler sans Keycloak.
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private static final String[] PUBLIC = {
            "/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**", "/docs/**",
            "/actuator/health", "/actuator/info",
            // QR code d'une attestation : verifie sans compte (MS4)
            "/api/attestations/verifications/*"
    };

    @Bean
    @Profile("!dev")
    public SecurityWebFilterChain securiteKeycloak(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(auth -> auth
                        .pathMatchers(PUBLIC).permitAll()
                        .pathMatchers("/actuator/**").hasRole("ADMIN")
                        .anyExchange().authenticated())
                .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurRoles())))
                .build();
    }

    @Bean
    @Profile("dev")
    public SecurityWebFilterChain securiteDev(ServerHttpSecurity http) {
        return http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(auth -> auth.anyExchange().permitAll())
                .build();
    }

    /** Transforme les roles du realm (realm_access.roles) en ROLE_xxx. */
    private static ReactiveJwtAuthenticationConverter convertisseurRoles() {
        ReactiveJwtAuthenticationConverter convertisseur = new ReactiveJwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(jwt -> Flux.fromIterable(roles(jwt)));
        return convertisseur;
    }

    private static List<GrantedAuthority> roles(Jwt jwt) {
        Map<String, Object> acces = jwt.getClaimAsMap("realm_access");
        if (acces == null || !(acces.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role.toString().toUpperCase()))
                .toList();
    }
}
