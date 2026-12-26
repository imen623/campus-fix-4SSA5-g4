package tn.esprit.campusfix.intervention.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI interventionOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Campus Fix - API Interventions")
                .description("Gestion des interventions, inspections, elements, codes et rapports")
                .version("1.0"))
                .servers(List.of(new Server()
                        .url("../")
                        .description("Acces direct ou via la Gateway")));
    }
}
