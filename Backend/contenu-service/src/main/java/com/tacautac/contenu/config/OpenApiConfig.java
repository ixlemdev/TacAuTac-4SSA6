package com.tacautac.contenu.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;

/** Bouton "Authorize" de Swagger : un jeton Keycloak, ou les en-têtes de test en profil "dev". */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI contenuOpenApi(Environment environnement) {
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
                        .title("MS2 contenu-service - Tac au Tac")
                        .version("0.0.1")
                        .description("Banque de sujets d'oral, questions de relance, parcours, modules et exercices."))
                // adresse relative : par la Gateway (8080) ou directement sur 8082
                .servers(List.of(new Server().url("/")))
                .components(composants)
                .addSecurityItem(exigence);
    }

    /** Ajoute le 401 aux endpoints protégés, et décrit toutes les erreurs au format ProblemDetail. */
    @Bean
    public OpenApiCustomizer erreursDocumentees() {
        return api -> {
            api.getComponents().addSchemas("Erreur", new ObjectSchema()
                    .addProperty("type", new StringSchema().example("about:blank"))
                    .addProperty("title", new StringSchema().example("Bad Request"))
                    .addProperty("status", new IntegerSchema().example(400))
                    .addProperty("detail", new StringSchema().example("Champs invalides : titre"))
                    .addProperty("instance", new StringSchema().example("/api/sujets"))
                    .addProperty("erreurs", new ObjectSchema().additionalProperties(new StringSchema())
                            .description("message par champ, seulement pour un corps invalide")));
            Content erreur = new Content().addMediaType("application/problem+json",
                    new MediaType().schema(new Schema<>().$ref("#/components/schemas/Erreur")));
            api.getPaths().forEach((url, chemin) -> chemin.readOperationsMap().forEach((methode, operation) -> {
                if (methode == PathItem.HttpMethod.GET && url.equals("/api/sujets/{id}")) {
                    operation.setSecurity(List.of());
                } else {
                    operation.getResponses().addApiResponse("401",
                            new ApiResponse().description("Jeton absent ou invalide"));
                }
                operation.getResponses().forEach((code, reponse) -> {
                    if (code.startsWith("4")) {
                        reponse.setContent(erreur);
                    }
                });
            }));
        };
    }

}
