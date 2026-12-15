package tn.esprit.oralup.profil.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI profilOpenApi() {
        return new OpenAPI().info(new Info()
                .title("OralUp - profil-service (MS1)")
                .description("Profils, roles metier, consentement vocal et groupes")
                .version("0.0.1"));
    }
}
