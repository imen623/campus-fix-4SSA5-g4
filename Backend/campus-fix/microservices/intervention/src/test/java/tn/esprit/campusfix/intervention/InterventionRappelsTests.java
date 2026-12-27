package tn.esprit.campusfix.intervention;

import feign.FeignException;
import feign.Request;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.campusfix.intervention.client.UserClient;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.dto.TechnicienIdentityResponse;
import tn.esprit.campusfix.intervention.repository.InterventionRepository;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:intervention-rappels-tests;MODE=MySQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class InterventionRappelsTests {

    private static final String PATH = "/api/interventions/mes-rappels";
    private static final String TOKEN = "rappels-technicien-test-token";
    private static final String BEARER = "Bearer " + TOKEN;
    private static final String SUBJECT = "45bb66eb-4874-4d15-a442-827c80d716aa";
    private static final long TECHNICIEN_ID = 7L;
    private static final long AUTRE_TECHNICIEN_ID = 8L;
    private static final ZoneId TUNIS = ZoneId.of("Africa/Tunis");
    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-20T10:00:00Z");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 20, 11, 0);
    private static final LocalDateTime TODAY_START = LocalDateTime.of(2026, 12, 20, 0, 0);
    private static final LocalDateTime TOMORROW_START = LocalDateTime.of(2026, 12, 21, 0, 0);

    @Autowired private MockMvc mvc;
    @Autowired private InterventionRepository repository;
    @Autowired private JsonMapper jsonMapper;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private RabbitTemplate rabbitTemplate;
    @MockitoBean private UserClient userClient;
    @MockitoBean private Clock clock;

    private long nextSignalementId;

    @BeforeEach
    void prepareFixtures() {
        repository.deleteAll();
        nextSignalementId = 100L;
        when(clock.instant()).thenReturn(FIXED_INSTANT);
        when(clock.getZone()).thenReturn(TUNIS);
        // Le decodeur est simule ; ces tests n'effectuent aucune validation cryptographique.
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String token = invocation.getArgument(0, String.class);
            String role = switch (token) {
                case TOKEN -> "TECHNICIEN";
                case "rappels-admin-test-token" -> "ADMIN";
                case "rappels-responsable-test-token" -> "RESPONSABLE_MAINTENANCE";
                case "rappels-etudiant-test-token" -> "ETUDIANT";
                default -> throw new BadJwtException("Jeton refuse par le decodeur de test");
            };
            return Jwt.withTokenValue(token).header("typ", "JWT").subject(SUBJECT)
                    .issuer("http://localhost:8180/realms/campus-fix")
                    .audience(List.of("campusfix-api"))
                    .issuedAt(Instant.now().minusSeconds(60)).expiresAt(Instant.now().plusSeconds(3600))
                    .claim("realm_access", Map.of("roles", List.of(role)))
                    .build();
        });
        when(userClient.retrieveCurrentUser(BEARER)).thenReturn(
                new TechnicienIdentityResponse(TECHNICIEN_ID, SUBJECT, "TECHNICIEN", "ACTIF"));
        clearInvocations(userClient, rabbitTemplate);
    }

    @Test
    void requiresAuthenticationBeforeCallingUser() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());

        assertThat(repository.count()).isZero();
        verifyNoInteractions(userClient, rabbitTemplate);
    }

    @Test
    void rejectsInvalidTokenBeforeCallingUser() throws Exception {
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer invalid-rappels-test-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(userClient, rabbitTemplate);
    }

    @ParameterizedTest
    @ValueSource(strings = {"rappels-admin-test-token", "rappels-responsable-test-token",
            "rappels-etudiant-test-token"})
    void onlyTechnicianRoleCanConsultPersonalReminders(String token) throws Exception {
        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());

        assertThat(repository.count()).isZero();
        verifyNoInteractions(userClient, rabbitTemplate);
    }

    @Test
    void returnsOnlyOwnPlannedRemindersWithTunisBoundariesAndSortedGroups() throws Exception {
        // Insertion volontairement desordonnee pour verifier le tri, independamment des identifiants.
        Intervention finJournee = intervention("Fin de journee", TECHNICIEN_ID, StatutIntervention.PLANIFIEE,
                TOMORROW_START.minusSeconds(1));
        Intervention hier = intervention("Retard de la veille", TECHNICIEN_ID, StatutIntervention.PLANIFIEE,
                TODAY_START.minusHours(2));
        Intervention maintenant = intervention("Exactement maintenant", TECHNICIEN_ID, StatutIntervention.PLANIFIEE,
                NOW);
        Intervention minuit = intervention("Minuit aujourd hui", TECHNICIEN_ID, StatutIntervention.PLANIFIEE,
                TODAY_START);
        Intervention apresMidi = intervention("Plus tard aujourd hui", TECHNICIEN_ID, StatutIntervention.PLANIFIEE,
                NOW.plusHours(2));
        Intervention retardRecent = intervention("Juste avant maintenant", TECHNICIEN_ID, StatutIntervention.PLANIFIEE,
                NOW.minusSeconds(1));
        intervention("Autre technicien", AUTRE_TECHNICIEN_ID, StatutIntervention.PLANIFIEE, TODAY_START);
        intervention("Sans affectation", null, StatutIntervention.PLANIFIEE, TODAY_START);
        intervention("Deja en cours", TECHNICIEN_ID, StatutIntervention.EN_COURS, TODAY_START);
        intervention("Deja terminee", TECHNICIEN_ID, StatutIntervention.TERMINEE, TODAY_START);
        intervention("Annulee", TECHNICIEN_ID, StatutIntervention.ANNULEE, TODAY_START);
        intervention("Exactement minuit demain", TECHNICIEN_ID, StatutIntervention.PLANIFIEE, TOMORROW_START);
        intervention("Apres demain", TECHNICIEN_ID, StatutIntervention.PLANIFIEE, TOMORROW_START.plusDays(1));
        String before = databaseSnapshot();

        String response = mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, BEARER)
                        .param("technicienId", Long.toString(AUTRE_TECHNICIEN_ID)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode result = jsonMapper.readTree(response);

        assertThat(result.path("technicienId").asLong()).isEqualTo(TECHNICIEN_ID);
        assertThat(LocalDateTime.parse(result.path("dateConsultation").asText())).isEqualTo(NOW);
        assertThat(reminderIds(result.path("enRetard")))
                .containsExactly(hier.getId(), minuit.getId(), retardRecent.getId());
        assertThat(reminderIds(result.path("aujourdhui")))
                .containsExactly(maintenant.getId(), apresMidi.getId(), finJournee.getId());
        assertReminder(result.path("enRetard").get(0), hier);
        assertReminder(result.path("enRetard").get(1), minuit);
        assertReminder(result.path("enRetard").get(2), retardRecent);
        assertReminder(result.path("aujourdhui").get(0), maintenant);
        assertReminder(result.path("aujourdhui").get(1), apresMidi);
        assertReminder(result.path("aujourdhui").get(2), finJournee);
        assertThat(databaseSnapshot()).isEqualTo(before);
        assertSingleUserLookup();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void returnsEmptyGroupsWhenNoReminderMatches() throws Exception {
        intervention("Autre technicien seulement", AUTRE_TECHNICIEN_ID, StatutIntervention.PLANIFIEE, TODAY_START);
        intervention("Demain seulement", TECHNICIEN_ID, StatutIntervention.PLANIFIEE, TOMORROW_START);
        intervention("En cours seulement", TECHNICIEN_ID, StatutIntervention.EN_COURS, NOW);
        String before = databaseSnapshot();

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isOk()).andExpect(jsonPath("$.technicienId").value(7))
                .andExpect(jsonPath("$.enRetard").isEmpty()).andExpect(jsonPath("$.aujourdhui").isEmpty());

        assertThat(databaseSnapshot()).isEqualTo(before);
        assertSingleUserLookup();
        verifyNoInteractions(rabbitTemplate);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidProfiles")
    void rejectsInvalidOrInactiveCurrentUser(String scenario, TechnicienIdentityResponse profile) throws Exception {
        when(userClient.retrieveCurrentUser(BEARER)).thenReturn(profile);
        intervention("Rappel propre conserve", TECHNICIEN_ID, StatutIntervention.PLANIFIEE, NOW);
        String before = databaseSnapshot();

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, BEARER)).andExpect(status().isForbidden());

        assertThat(databaseSnapshot()).isEqualTo(before);
        assertSingleUserLookup();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void returnsServiceUnavailableWhenUserServiceIsUnavailable() throws Exception {
        when(userClient.retrieveCurrentUser(BEARER)).thenThrow(new FeignException.ServiceUnavailable(
                "User indisponible", userRequest(), new byte[0], Map.of()));
        intervention("Rappel conserve", TECHNICIEN_ID, StatutIntervention.PLANIFIEE, NOW);
        String before = databaseSnapshot();

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, BEARER))
                .andExpect(status().isServiceUnavailable());

        assertThat(databaseSnapshot()).isEqualTo(before);
        assertSingleUserLookup();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void rejectsAccountNotLinkedByUserService() throws Exception {
        when(userClient.retrieveCurrentUser(BEARER)).thenThrow(new FeignException.NotFound(
                "Compte User non lie", userRequest(), new byte[0], Map.of()));
        intervention("Rappel conserve", TECHNICIEN_ID, StatutIntervention.PLANIFIEE, NOW);
        String before = databaseSnapshot();

        mvc.perform(get(PATH).header(HttpHeaders.AUTHORIZATION, BEARER)).andExpect(status().isForbidden());

        assertThat(databaseSnapshot()).isEqualTo(before);
        assertSingleUserLookup();
        verifyNoInteractions(rabbitTemplate);
    }

    private static Stream<Arguments> invalidProfiles() {
        return Stream.of(
                Arguments.of("profil absent", (Object) null),
                Arguments.of("id absent", new TechnicienIdentityResponse(null, SUBJECT, "TECHNICIEN", "ACTIF")),
                Arguments.of("id nul", new TechnicienIdentityResponse(0L, SUBJECT, "TECHNICIEN", "ACTIF")),
                Arguments.of("id negatif", new TechnicienIdentityResponse(-1L, SUBJECT, "TECHNICIEN", "ACTIF")),
                Arguments.of("autre sujet Keycloak", new TechnicienIdentityResponse(TECHNICIEN_ID,
                        "un-autre-sujet", "TECHNICIEN", "ACTIF")),
                Arguments.of("lien Keycloak absent", new TechnicienIdentityResponse(TECHNICIEN_ID,
                        null, "TECHNICIEN", "ACTIF")),
                Arguments.of("role non technicien", new TechnicienIdentityResponse(TECHNICIEN_ID,
                        SUBJECT, "ETUDIANT", "ACTIF")),
                Arguments.of("compte inactif", new TechnicienIdentityResponse(TECHNICIEN_ID,
                        SUBJECT, "TECHNICIEN", "INACTIF")),
                Arguments.of("compte suspendu", new TechnicienIdentityResponse(TECHNICIEN_ID,
                        SUBJECT, "TECHNICIEN", "SUSPENDU")));
    }

    private Intervention intervention(String description, Long technicienId,
            StatutIntervention statut, LocalDateTime datePlanifiee) {
        Intervention result = new Intervention();
        result.setDescription(description);
        result.setDatePlanifiee(datePlanifiee);
        result.setTechnicienAffecteId(technicienId);
        result.setStatut(statut);
        result.setSignalementId(nextSignalementId++);
        result.setEquipementId(1L);
        result.setDemandeurId(1L);
        result.setDateCreation(TODAY_START.minusDays(2));
        result.setDateMiseAJour(TODAY_START.minusDays(1));
        return repository.save(result);
    }

    private List<Long> reminderIds(JsonNode reminders) {
        assertThat(reminders.isArray()).isTrue();
        List<Long> result = new ArrayList<>();
        for (int index = 0; index < reminders.size(); index++) {
            result.add(reminders.get(index).path("interventionId").asLong());
        }
        return result;
    }

    private void assertReminder(JsonNode reminder, Intervention expected) {
        assertThat(reminder.path("interventionId").asLong()).isEqualTo(expected.getId().longValue());
        assertThat(reminder.path("description").asText()).isEqualTo(expected.getDescription());
        assertThat(reminder.path("signalementId").asLong()).isEqualTo(expected.getSignalementId().longValue());
        assertThat(LocalDateTime.parse(reminder.path("datePlanifiee").asText())).isEqualTo(expected.getDatePlanifiee());
    }

    private void assertSingleUserLookup() {
        verify(userClient).retrieveCurrentUser(BEARER);
        verifyNoMoreInteractions(userClient);
    }

    private String databaseSnapshot() {
        return jsonMapper.writeValueAsString(repository.findAll(Sort.by("id")));
    }

    private Request userRequest() {
        return Request.create(Request.HttpMethod.GET, "http://user/users/me", Map.of(),
                new byte[0], StandardCharsets.UTF_8, null);
    }
}
