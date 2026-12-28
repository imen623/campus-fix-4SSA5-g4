package tn.esprit.campusfix.roomresource.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    /** Documente les refus de securite communs a tous les endpoints. */
    @Bean
    public OperationCustomizer securityResponses() {
        return (operation, handlerMethod) -> {
            operation.getResponses()
                    .addApiResponse("401", new ApiResponse().description("Jeton absent ou invalide"))
                    .addApiResponse("403", new ApiResponse().description("Role insuffisant ou reservation d'un autre utilisateur"));
            return operation;
        };
    }

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .info(new Info()
                        .title("CampusFix - Room & Resource Microservice API")
                        .version("1.0.0")
                        .description("API REST de gestion des salles, equipements universitaires et moteur de reservation avec prevention des conflits temporels.")
                        .contact(new Contact()
                                .name("CampusFix Team")
                                .email("contact@campusfix.esprit.tn"))
                        .license(new License().name("Apache 2.0").url("https://springdoc.org")))
                .servers(List.of(new Server()
                        .url("../")
                        .description("Acces direct ou via la Gateway")));
    }
}
