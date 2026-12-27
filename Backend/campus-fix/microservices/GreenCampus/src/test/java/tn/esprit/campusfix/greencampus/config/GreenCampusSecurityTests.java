package tn.esprit.campusfix.greencampus.config;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Security-only HTTP slice: no database, broker, discovery or remote service is started.
@WebMvcTest(controllers = GreenCampusSecurityTests.ProbeController.class)
@ContextConfiguration(classes = {SecurityConfig.class, GreenCampusSecurityTests.ProbeController.class})
class GreenCampusSecurityTests {

    @Autowired private MockMvc mvc;
    @MockitoBean private JwtDecoder jwtDecoder;

    @BeforeEach
    void decodeTestTokens() {
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String token = invocation.getArgument(0);
            List<String> roles = switch (token) {
                case "admin-test" -> List.of("ADMIN");
                case "responsable-test" -> List.of("RESPONSABLE_MAINTENANCE");
                case "technicien-test" -> List.of("TECHNICIEN");
                case "etudiant-test" -> List.of("ETUDIANT");
                case "sans-role-test" -> List.of();
                default -> throw new BadJwtException("Jeton rejeté dans le test");
            };
            return Jwt.withTokenValue(token).header("typ", "JWT").subject("test-user")
                    .issuedAt(Instant.now().minusSeconds(10)).expiresAt(Instant.now().plusSeconds(300))
                    .claim("realm_access", Map.of("roles", roles)).build();
        });
    }

    @Test
    void anonymousAndInvalidTokensReceiveJsonUnauthorizedWithBearerChallenge() throws Exception {
        mvc.perform(get("/api/bilans-journaliers")).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(header().string("WWW-Authenticate", matchesPattern("Bearer(?: .+)?")));
        mvc.perform(get("/api/alertes").header("Authorization", "Bearer invalid-test"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/v3/api-docs", "/swagger-ui/index.html"})
    void healthAndDocumentationArePublic(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/bilans-journaliers", "/api/alertes", "/api/profils-equipements"})
    void managerCanReadBusinessData(String path) throws Exception {
        mvc.perform(get(path).header("Authorization", "Bearer responsable-test")).andExpect(status().isOk());
        mvc.perform(head(path).header("Authorization", "Bearer responsable-test")).andExpect(status().isOk());
    }

    @Test
    void managerCanOnlyTreatAlertsAmongWriteOperations() throws Exception {
        mvc.perform(patch("/api/alertes/4/traiter").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/profils-equipements").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
        mvc.perform(post("/api/bilans-journaliers/calculer").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/profils-equipements/4").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/alertes/4/autre").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerCannotGenerateCsvOrReadInternalMetrics() throws Exception {
        mvc.perform(get("/api/bilans-journaliers/csv").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isForbidden());
        mvc.perform(head("/api/bilans-journaliers/csv").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isForbidden());
    }

    @Test
    void administratorCanReadGenerateAndWriteWithoutCsrfOrSession() throws Exception {
        mvc.perform(get("/api/bilans-journaliers/csv").header("Authorization", "Bearer admin-test"))
                .andExpect(status().isOk());
        mvc.perform(get("/actuator/metrics").header("Authorization", "Bearer admin-test"))
                .andExpect(status().isOk());
        var result = mvc.perform(post("/api/profils-equipements").header("Authorization", "Bearer admin-test"))
                .andExpect(status().isOk()).andReturn();
        assertThat(result.getRequest().getSession(false)).isNull();
        assertThat(result.getResponse().getCookie("JSESSIONID")).isNull();
        mvc.perform(delete("/api/profils-equipements/4").header("Authorization", "Bearer admin-test"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/test-unlisted").header("Authorization", "Bearer admin-test"))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"technicien-test", "etudiant-test", "sans-role-test"})
    void unrelatedRolesCannotReadOrTreatAlerts(String token) throws Exception {
        mvc.perform(get("/api/alertes").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/alertes/4/traiter").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @RestController
    static class ProbeController {
        @GetMapping({"/api/bilans-journaliers", "/api/alertes", "/api/profils-equipements",
                "/api/bilans-journaliers/csv", "/actuator/health", "/actuator/metrics",
                "/v3/api-docs", "/swagger-ui/index.html"})
        Map<String, Boolean> read() {
            return Map.of("ok", true);
        }

        @PostMapping({"/api/profils-equipements", "/api/bilans-journaliers/calculer", "/api/test-unlisted"})
        Map<String, Boolean> create() {
            return Map.of("ok", true);
        }

        @PatchMapping({"/api/alertes/4/traiter", "/api/alertes/4/autre"})
        Map<String, Boolean> patchAlert() {
            return Map.of("ok", true);
        }

        @DeleteMapping("/api/profils-equipements/4")
        Map<String, Boolean> remove() {
            return Map.of("ok", true);
        }
    }
}
