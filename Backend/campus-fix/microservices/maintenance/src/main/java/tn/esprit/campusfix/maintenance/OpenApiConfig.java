package tn.esprit.campusfix.maintenance;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI maintenanceOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Campus Fix - API Maintenance")
                .description("Gestion des tickets de maintenance, des affectations et des commentaires")
                .version("1.0"))
                .servers(List.of(new Server()
                        .url("../")
                        .description("Acces direct ou via la Gateway")));
    }
}
