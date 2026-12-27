package tn.esprit.campusfix.event.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Démarre Event avec le vrai fichier src/main/resources/application.properties.
 * Seules la base (H2) et Eureka sont remplacés ; l'adresse de Keycloak pointe vers un port fermé.
 */
@SpringBootTest(properties = {
        "spring.config.location=file:src/main/resources/application.properties",
        "KEYCLOAK_ISSUER_URI=http://localhost:1/realms/campus-fix",
        "SECURITY_ENABLED=true",
        "SPRING_PROFILES_ACTIVE=test",
        "spring.datasource.url=jdbc:h2:mem:event-main-config;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class EventMainConfigurationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("Keycloak et RabbitMQ éteints : le service démarre et la lecture publique répond")
    void demarreSansKeycloak() throws Exception {
        mvc.perform(get("/api/events")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    @DisplayName("La configuration principale protège les écritures")
    void securiteActive() throws Exception {
        mvc.perform(patch("/api/events/1/publish")).andExpect(status().isUnauthorized());
    }
}
