package tn.esprit.campusfix.event.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tn.esprit.campusfix.event.dto.EvenementRequest;
import tn.esprit.campusfix.event.dto.EvenementResponse;
import tn.esprit.campusfix.event.dto.ParticipationRequest;
import tn.esprit.campusfix.event.dto.ParticipationResponse;
import tn.esprit.campusfix.event.service.EvenementService;
import tn.esprit.campusfix.event.service.ParticipationService;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests des règles d'accès avec la sécurité activée.
 * Seul le décodeur JWT est simulé : la chaîne de filtres et la conversion des rôles sont réelles.
 */
@SpringBootTest(properties = {
        "event.security.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:event-security;DB_CLOSE_DELAY=-1;MODE=MySQL"
})
@AutoConfigureMockMvc
class EventSecurityTest {

    private static final String EVENT_JSON = """
            {"titre":"Test securite","dateDebut":"2030-01-10T10:00:00","dateFin":"2030-01-10T12:00:00",
             "organisateurId":5,"capaciteMax":20}""";
    private static final String REGISTRATION_JSON = "{\"utilisateurId\":101}";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private EvenementService evenementService;

    @MockitoBean
    private ParticipationService participationService;

    @BeforeEach
    void preparer() {
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String token = invocation.getArgument(0);
            List<String> roles = switch (token) {
                case "admin-test" -> List.of("ADMIN");
                case "responsable-test" -> List.of("RESPONSABLE_EVENEMENT");
                case "etudiant-test" -> List.of("ETUDIANT");
                case "technicien-test" -> List.of("TECHNICIEN");
                case "sans-role-test" -> List.of();
                default -> throw new BadJwtException("Jeton rejeté par le décodeur de test");
            };
            return Jwt.withTokenValue(token).header("typ", "JWT")
                    .subject("utilisateur-test")
                    .issuedAt(Instant.now().minusSeconds(10))
                    .expiresAt(Instant.now().plusSeconds(300))
                    .claim("realm_access", Map.of("roles", roles))
                    .build();
        });

        EvenementResponse evenement = new EvenementResponse();
        evenement.setId(1L);
        when(evenementService.creerEvenement(any(EvenementRequest.class))).thenReturn(evenement);
        when(evenementService.modifierEvenement(anyLong(), any(EvenementRequest.class))).thenReturn(evenement);
        when(evenementService.publierEvenement(anyLong())).thenReturn(evenement);
        when(evenementService.annulerEvenement(anyLong())).thenReturn(evenement);
        when(evenementService.trouverParId(anyLong())).thenReturn(evenement);

        ParticipationResponse participation = new ParticipationResponse();
        participation.setUtilisateurId(101L);
        when(participationService.inscrire(anyLong(), any(ParticipationRequest.class))).thenReturn(participation);
    }

    // ---------- Lecture publique ----------

    @ParameterizedTest
    @ValueSource(strings = {"/api/events", "/api/events?statut=PUBLIE", "/api/events/1",
            "/v3/api-docs", "/swagger-ui/index.html", "/actuator/health"})
    @DisplayName("Endpoints publics : 200 sans jeton")
    void publicSansJeton(String url) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Swagger déclare l'authentification Bearer")
    void swaggerDeclareBearer() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    // ---------- 401 : pas de jeton ou jeton invalide ----------

    @ParameterizedTest
    @CsvSource({
            "POST,   /api/events",
            "PUT,    /api/events/1",
            "DELETE, /api/events/1",
            "PATCH,  /api/events/1/publish",
            "PATCH,  /api/events/1/cancel",
            "POST,   /api/events/1/registrations",
            "DELETE, /api/events/1/registrations/101",
            "GET,    /api/events/1/registrations",
            "GET,    /api/events/users/101/registrations",
            "HEAD,   /api/events/1/registrations",
            "GET,    /actuator/info"
    })
    @DisplayName("Endpoints protégés : 401 sans jeton")
    void protegeSansJeton(String methode, String url) throws Exception {
        mvc.perform(requete(methode, url)).andExpect(status().isUnauthorized());
        verifyNoInteractions(evenementService, participationService);
    }

    @Test
    @DisplayName("401 avec un jeton invalide")
    void jetonInvalide() throws Exception {
        mvc.perform(avecJeton(requete("POST", "/api/events"), "jeton-invalide"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(evenementService);
    }

    // ---------- 403 : mauvais rôle ----------

    @ParameterizedTest
    @CsvSource({
            "etudiant-test,    POST,   /api/events",
            "technicien-test,  POST,   /api/events",
            "sans-role-test,   POST,   /api/events",
            "etudiant-test,    PUT,    /api/events/1",
            "etudiant-test,    DELETE, /api/events/1",
            "etudiant-test,    PATCH,  /api/events/1/publish",
            "etudiant-test,    PATCH,  /api/events/1/cancel",
            "responsable-test, POST,   /api/events/1/registrations",
            "technicien-test,  POST,   /api/events/1/registrations",
            "responsable-test, DELETE, /api/events/1/registrations/101",
            "responsable-test, GET,    /actuator/info"
    })
    @DisplayName("403 avec un mauvais rôle")
    void mauvaisRole(String token, String methode, String url) throws Exception {
        mvc.perform(avecJeton(requete(methode, url), token)).andExpect(status().isForbidden());
        verifyNoInteractions(evenementService, participationService);
    }

    // ---------- 2xx : bon rôle ----------

    @ParameterizedTest
    @CsvSource({
            "responsable-test, POST,   /api/events,                       201",
            "admin-test,       POST,   /api/events,                       201",
            "responsable-test, PUT,    /api/events/1,                     200",
            "admin-test,       PUT,    /api/events/1,                     200",
            "responsable-test, DELETE, /api/events/1,                     204",
            "admin-test,       DELETE, /api/events/1,                     204",
            "responsable-test, PATCH,  /api/events/1/publish,             200",
            "admin-test,       PATCH,  /api/events/1/publish,             200",
            "responsable-test, PATCH,  /api/events/1/cancel,              200",
            "admin-test,       PATCH,  /api/events/1/cancel,              200",
            "etudiant-test,    POST,   /api/events/1/registrations,       201",
            "admin-test,       POST,   /api/events/1/registrations,       201",
            "etudiant-test,    DELETE, /api/events/1/registrations/101,   204",
            "admin-test,       DELETE, /api/events/1/registrations/101,   204",
            "sans-role-test,   GET,    /api/events/1/registrations,       200",
            "sans-role-test,   GET,    /api/events/users/101/registrations, 200"
    })
    @DisplayName("2xx avec le bon rôle")
    void bonRole(String token, String methode, String url, int statut) throws Exception {
        mvc.perform(avecJeton(requete(methode, url), token)).andExpect(status().is(statut));
    }

    private static MockHttpServletRequestBuilder requete(String methode, String url) {
        MockHttpServletRequestBuilder builder = request(HttpMethod.valueOf(methode), url);
        if (methode.equals("POST") || methode.equals("PUT")) {
            builder.contentType(MediaType.APPLICATION_JSON)
                    .content(url.endsWith("/registrations") ? REGISTRATION_JSON : EVENT_JSON);
        }
        return builder;
    }

    private static MockHttpServletRequestBuilder avecJeton(MockHttpServletRequestBuilder builder, String token) {
        return builder.header("Authorization", "Bearer " + token);
    }
}
