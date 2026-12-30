package com.tacautac.notification.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Bouton "Authorize" de Swagger : un jeton Keycloak, ou les en-têtes de test en profil "dev". */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI notificationOpenApi(Environment environnement) {
        Components composants = new Components();
        SecurityRequirement exigence = new SecurityRequirement();
        if (environnement.acceptsProfiles(Profiles.of("dev"))) {
            for (String enTete : new String[] {"X-Utilisateur-Id", "X-Utilisateur-Roles"}) {
                composants.addSecuritySchemes(enTete, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.HEADER).name(enTete));
                exigence.addList(enTete);
            }
        } else {
            composants.addSecuritySchemes("bearerAuth", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
            exigence.addList("bearerAuth");
        }
        return new OpenAPI()
                .info(new Info()
                        .title("MS6 notification-service - Tac au Tac")
                        .version("0.0.1")
                        .description("Notifications en temps réel et par e-mail, préférences et rappels d'entraînement."))
                // adresse relative : par la Gateway (8080) ou directement sur 8086
                .servers(List.of(new Server().url("/")))
                .components(composants)
                .addSecurityItem(exigence);
    }

}
