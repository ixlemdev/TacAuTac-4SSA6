package tn.esprit.tacautac.profil.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger : bouton "Authorize" pour coller un JWT Keycloak. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI profilOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Tac au Tac - MS1 profil-service").version("1.0.0")
                        .description("Profils, consentement vocal, établissements et groupes"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
