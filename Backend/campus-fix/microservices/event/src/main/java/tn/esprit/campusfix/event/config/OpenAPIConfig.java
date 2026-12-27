package tn.esprit.campusfix.event.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration de la documentation OpenAPI / Swagger du service Event.
 */
@Configuration
public class OpenAPIConfig {

    @Bean
    public OpenAPI eventServiceOpenAPI() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .info(new Info()
                        .title("Event Service API")
                        .description("API REST du microservice Event pour la plateforme universitaire Campus-Fix")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Campus-Fix Team")
                                .email("contact@campusfix.tn")))
                .servers(List.of(new Server()
                        .url("../")
                        .description("Acces direct ou via la Gateway")));
    }
}
