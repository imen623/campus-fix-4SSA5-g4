package tn.esprit.campusfix.lostfound.client;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.esprit.campusfix.lostfound.JwtTestConfig;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Vrais clients Feign face à un serveur HTTP local qui reprend les chemins de user, room-resource et event. */
@SpringBootTest(properties = {"integration.mock-enabled=false",
        "spring.datasource.url=jdbc:h2:mem:lostfound_feign;DB_CLOSE_DELAY=-1;MODE=MySQL"})
@AutoConfigureMockMvc
@Import(JwtTestConfig.class)
class FeignIntegrationTest {

    private static final Map<String, String> BODIES = new ConcurrentHashMap<>();
    private static final Map<String, Integer> ERRORS = new ConcurrentHashMap<>();
    private static final List<String> CALLS = new CopyOnWriteArrayList<>();
    private static final HttpServer SERVER = start();

    @Autowired
    private MockMvc mvc;

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                CALLS.add(path + " " + exchange.getRequestHeaders().getFirst("Authorization"));
                String body = BODIES.getOrDefault(path, "{}");
                int status = ERRORS.getOrDefault(path, BODIES.containsKey(path) ? 200 : 404);
                byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void urls(DynamicPropertyRegistry registry) {
        for (String service : List.of("user", "room", "event")) {
            registry.add("integration." + service + "-service.url",
                    () -> "http://localhost:" + SERVER.getAddress().getPort());
        }
    }

    @AfterAll
    static void stop() {
        SERVER.stop(0);
    }

    @BeforeEach
    void contracts() {
        BODIES.clear();
        ERRORS.clear();
        CALLS.clear();
        String user = "{\"id\":7,\"nom\":\"Ben Ali\",\"prenom\":\"Sami\",\"email\":\"sami@esprit.tn\",\"role\":\"ETUDIANT\",\"statut\":\"%s\"}";
        BODIES.put("/users/me", user.formatted("ACTIF"));
        BODIES.put("/users/7", user.formatted("ACTIF"));
        BODIES.put("/api/rooms/3", "{\"id\":3,\"nom\":\"Salle B201\",\"type\":\"SALLE\",\"statut\":\"DISPONIBLE\"}");
        BODIES.put("/api/events/4", "{\"id\":4,\"titre\":\"Hackathon\",\"dateDebut\":\"2026-12-30T10:00:00\"}");
    }

    private ResultActions create(String role, String extra) throws Exception {
        return mvc.perform(post("/api/declarations").header("Authorization", "Bearer " + role)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"titre\":\"Sac\",\"categorie\":\"SAC\",\"typeDeclaration\":\"TROUVE\"" + extra + "}"));
    }

    @Test
    @DisplayName("Bons chemins, jeton relayé, réponse enrichie")
    void callsRealContracts() throws Exception {
        create("ETUDIANT", ",\"salleId\":3,\"eventId\":4").andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.declarantNom").value("Ben Ali Sami"))
                .andExpect(jsonPath("$.salleNom").value("Salle B201"))
                .andExpect(jsonPath("$.eventTitre").value("Hackathon"));
        // Trois appels seulement : les verifications servent aussi a l'enrichissement.
        assertEquals(List.of("/users/me Bearer ETUDIANT", "/api/rooms/3 Bearer ETUDIANT",
                "/api/events/4 Bearer ETUDIANT"), CALLS);
    }

    @Test
    @DisplayName("Référence inexistante → 404, compte non lié ou inactif → 403")
    void invalidReferences() throws Exception {
        create("ETUDIANT", ",\"salleId\":99").andExpect(status().isNotFound());
        create("ETUDIANT", ",\"eventId\":99").andExpect(status().isNotFound());
        create("ADMIN", ",\"userId\":99").andExpect(status().isNotFound());
        BODIES.put("/users/me", "{\"id\":7,\"statut\":\"SUSPENDU\"}");
        create("ETUDIANT", "").andExpect(status().isForbidden());
        BODIES.remove("/users/me");
        create("ETUDIANT", "").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Service en panne → 503 à la création, lecture toujours possible et un seul appel")
    void unavailableService() throws Exception {
        create("ADMIN", ",\"userId\":7").andExpect(status().isCreated());
        create("ADMIN", ",\"userId\":7").andExpect(status().isCreated());
        // Panne complete de User, y compris pour les auteurs 1 a 4 des donnees initiales
        List.of("me", "1", "2", "3", "4", "7").forEach(id -> ERRORS.put("/users/" + id, 500));
        create("ETUDIANT", "").andExpect(status().isServiceUnavailable());
        create("ADMIN", ",\"userId\":7").andExpect(status().isServiceUnavailable());
        ERRORS.put("/api/rooms/3", 503);
        ERRORS.remove("/users/me");
        create("ETUDIANT", ",\"salleId\":3").andExpect(status().isServiceUnavailable());

        CALLS.clear();
        mvc.perform(get("/api/declarations").header("Authorization", "Bearer ETUDIANT")).andExpect(status().isOk());
        assertEquals(1, CALLS.stream().filter(call -> call.startsWith("/users/")).count());
    }
}
