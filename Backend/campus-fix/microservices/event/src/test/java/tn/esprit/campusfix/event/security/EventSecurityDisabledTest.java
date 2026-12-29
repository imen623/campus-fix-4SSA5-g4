package tn.esprit.campusfix.event.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Avec event.security.enabled=false (valeur du profil de test), aucun jeton n'est demandé ni vérifié.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:event-open;DB_CLOSE_DELAY=-1;MODE=MySQL")
@AutoConfigureMockMvc
class EventSecurityDisabledTest {

    @Autowired
    private MockMvc mvc;

    @Test
    @DisplayName("Sécurité désactivée : les endpoints répondent sans jeton")
    void accessibleSansJeton() throws Exception {
        mvc.perform(get("/api/events/users/101/registrations")).andExpect(status().isOk());
        // 404 du service, et non 401 : l'écriture a bien atteint le code métier.
        mvc.perform(delete("/api/events/999999")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Sécurité désactivée : un jeton présent est ignoré")
    void jetonIgnore() throws Exception {
        mvc.perform(get("/api/events").header("Authorization", "Bearer jeton-quelconque"))
                .andExpect(status().isOk());
    }
}
