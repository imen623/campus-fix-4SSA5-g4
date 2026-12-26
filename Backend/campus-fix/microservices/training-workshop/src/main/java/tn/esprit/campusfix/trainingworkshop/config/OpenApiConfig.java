package tn.esprit.campusfix.trainingworkshop.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI trainingWorkshopOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Campus Fix - API Formations & Ateliers")
                        .description("CRUD des formations, sessions, inscriptions et presences aux ateliers")
                        .version("1.0"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Token JWT Keycloak (requis si training.security.enabled=true)")))
                .servers(List.of(new Server()
                        .url("../")
                        .description("Acces direct ou via la Gateway")));
    }
}
