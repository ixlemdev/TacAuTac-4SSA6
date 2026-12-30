package com.tacautac.contenu.config;

import com.tacautac.contenu.securite.ErreursSecurite;
import com.tacautac.contenu.securite.FiltreEnTetes;
import jakarta.servlet.DispatcherType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer.FrameOptionsConfig;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

/**
 * Sans profil : jeton JWT du realm Keycloak tacautac.
 * Profil "dev" : l'utilisateur est lu dans des en-têtes. Les règles d'accès sont les mêmes.
 */
@Configuration
public class SecurityConfig {

    private static final String[] PUBLIC = {
            "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/actuator/health", "/actuator/info",
            // lu par Prometheus, et jamais routé par la Gateway
            "/actuator/prometheus"
    };

    private final ErreursSecurite erreurs;

    public SecurityConfig(ErreursSecurite erreurs) {
        this.erreurs = erreurs;
    }

    @Bean
    @Profile("!dev")
    public SecurityFilterChain securiteKeycloak(HttpSecurity http) throws Exception {
        reglesCommunes(http);
        http.oauth2ResourceServer(rs -> rs.authenticationEntryPoint(erreurs).accessDeniedHandler(erreurs)
                .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurRoles())));
        return http.build();
    }

    @Bean
    @Profile("dev")
    public SecurityFilterChain securiteDev(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth.requestMatchers(
                        PathPatternRequestMatcher.withDefaults().matcher("/h2-console/**")).permitAll())
                .headers(h -> h.frameOptions(FrameOptionsConfig::sameOrigin));
        reglesCommunes(http);
        http.addFilterBefore(new FiltreEnTetes(), AnonymousAuthenticationFilter.class);
        return http.build();
    }

    private void reglesCommunes(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e.authenticationEntryPoint(erreurs).accessDeniedHandler(erreurs))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(PUBLIC).permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/sujets/tirage").authenticated()
                        // ouvert tant que seance-service (MS3) appelle ce endpoint sans jeton
                        .requestMatchers(HttpMethod.GET, "/api/sujets/{id}").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/**").hasRole("FORMATEUR")
                        .requestMatchers(HttpMethod.PUT, "/api/**").hasAnyRole("FORMATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/**").hasAnyRole("FORMATEUR", "ADMIN")
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll());
    }

    /** Transforme les rôles du realm (realm_access.roles) en ROLE_xxx. */
    private static JwtAuthenticationConverter convertisseurRoles() {
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(SecurityConfig::roles);
        return convertisseur;
    }

    private static Collection<GrantedAuthority> roles(Jwt jwt) {
        Map<String, Object> acces = jwt.getClaimAsMap("realm_access");
        if (acces == null || !(acces.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role.toString().toUpperCase()))
                .toList();
    }
}
