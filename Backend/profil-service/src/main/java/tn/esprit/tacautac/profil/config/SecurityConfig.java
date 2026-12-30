package tn.esprit.tacautac.profil.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import tn.esprit.tacautac.profil.securite.KeycloakRoles;

/**
 * Sécurité Keycloak : chaque requête doit porter un JWT du realm tacautac.
 * Rôles : APPRENANT, FORMATEUR, ADMIN, et SERVICE pour les appels entre microservices.
 * Les règles fines (propriétaire, formateur du groupe) sont vérifiées dans les services.
 */
@Configuration
@Profile("!dev")
public class SecurityConfig {

    private static final String[] PUBLIC = {
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health", "/actuator/info"
    };

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC).permitAll()
                        // les autres endpoints Actuator (metrics) : ADMIN seulement
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/etablissements", "/api/groupes").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/etablissements/**").hasAnyRole("FORMATEUR", "ADMIN")
                        // APPRENANT aussi : il peut lire ses propres groupes (le service vérifie membreId = son id)
                        .requestMatchers(HttpMethod.GET, "/api/groupes").hasAnyRole("APPRENANT", "FORMATEUR", "ADMIN", "SERVICE")
                        .requestMatchers("/api/groupes/**").hasAnyRole("FORMATEUR", "ADMIN", "SERVICE")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(rs -> rs.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter())));
        return http.build();
    }

    /** Transforme realm_access.roles en autorités ROLE_xxx. */
    @Bean
    public JwtAuthenticationConverter jwtConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> KeycloakRoles.roles(jwt).stream()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList());
        return converter;
    }
}
