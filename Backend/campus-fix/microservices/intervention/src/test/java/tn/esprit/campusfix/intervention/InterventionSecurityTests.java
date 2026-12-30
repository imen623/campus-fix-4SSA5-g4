package tn.esprit.campusfix.intervention;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.campusfix.intervention.client.UserClient;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.dto.TechnicienIdentityResponse;
import tn.esprit.campusfix.intervention.repository.InterventionRepository;
import tn.esprit.campusfix.intervention.service.InterventionService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:intervention-security;MODE=MySQL;DB_CLOSE_DELAY=-1"
})
@ActiveProfiles("test")
@AutoConfigureMockMvc
class InterventionSecurityTests {
    @Autowired private MockMvc mvc;
    @Autowired private InterventionRepository repository;
    @Autowired private InterventionService service;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private RabbitTemplate rabbitTemplate;
    @MockitoBean private UserClient userClient;

    @BeforeEach
    void prepareFixtures() {
        repository.deleteAll();
        clearInvocations(rabbitTemplate);
        // Seul le decodeur est simule : la chaine HTTP et la conversion des roles sont reelles.
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String token = invocation.getArgument(0);
            List<String> roles = switch (token) {
                case "admin-test" -> List.of("ADMIN");
                case "responsable-test" -> List.of("RESPONSABLE_MAINTENANCE");
                case "technicien-test" -> List.of("TECHNICIEN");
                case "etudiant-test" -> List.of("ETUDIANT");
                case "sans-role-test" -> List.of();
                default -> throw new BadJwtException("Jeton rejete par le decodeur de test");
            };
            return Jwt.withTokenValue(token).header("typ", "JWT")
                    .subject("keycloak-technicien-7")
                    .issuedAt(Instant.now().minusSeconds(10))
                    .expiresAt(Instant.now().plusSeconds(300))
                    .claim("realm_access", Map.of("roles", roles))
                    .build();
        });
        when(userClient.retrieveIdentity(eq(7L), anyString())).thenReturn(
                new TechnicienIdentityResponse(7L, "keycloak-technicien-7", "TECHNICIEN", "ACTIF"));
        when(userClient.retrieveIdentity(eq(8L), anyString())).thenReturn(
                new TechnicienIdentityResponse(8L, "keycloak-autre", "TECHNICIEN", "ACTIF"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"interventions", "inspections", "rapports", "elements", "codes", "elements-inspection"})
    void rejectsAnonymousCallsOnEveryResource(String resource) throws Exception {
        mvc.perform(get("/api/" + resource)).andExpect(status().isUnauthorized());
        assertThat(repository.count()).isZero();
        verifyNoInteractions(rabbitTemplate, userClient);
    }

    @Test
    void rejectsInvalidToken() throws Exception {
        mvc.perform(get("/api/interventions").header("Authorization", "Bearer invalide-test"))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"etudiant-test", "sans-role-test"})
    void rejectsAuthenticatedAccountsWithoutInterventionRole(String token) throws Exception {
        mvc.perform(get("/api/interventions").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin-test", "responsable-test", "technicien-test"})
    void acceptsAllThreeBusinessRoles(String token) throws Exception {
        mvc.perform(get("/api/interventions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
    }

    @Test
    void exposesHealthWithoutInternalDetailsAndProtectsOtherActuatorEndpoints() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/actuator/metrics").header("Authorization", "Bearer technicien-test"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").header("Authorization", "Bearer admin-test"))
                .andExpect(status().isOk());
    }

    @Test
    void exposesSwaggerWithBearerAuthorization() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"admin-test", "responsable-test"})
    void managerCreatesUnassignedPlannedInterventionWithoutCsrf(String token) throws Exception {
        mvc.perform(post("/api/interventions").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body(null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PLANIFIEE"));
        assertThat(repository.findAll()).singleElement().satisfies(value ->
                assertThat(value.getTechnicienAffecteId()).isNull());
        verifyNoInteractions(userClient, rabbitTemplate);
    }

    @Test
    void technicianCreatesInterventionForHisLinkedUserAccount() throws Exception {
        mvc.perform(post("/api/interventions").header("Authorization", "Bearer technicien-test")
                .contentType(MediaType.APPLICATION_JSON).content(body(7L)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.technicienAffecteId").value(7));
        verify(userClient).retrieveIdentity(7L, "Bearer technicien-test");
    }

    @Test
    void technicianCannotCreateInterventionAssignedToAnotherUser() throws Exception {
        mvc.perform(post("/api/interventions").header("Authorization", "Bearer technicien-test")
                .contentType(MediaType.APPLICATION_JSON).content(body(8L)))
                .andExpect(status().isForbidden());
        assertThat(repository.count()).isZero();
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void technicianCannotUseInactiveOrUnlinkedAccount() throws Exception {
        for (TechnicienIdentityResponse invalid : List.of(
                new TechnicienIdentityResponse(7L, null, "TECHNICIEN", "ACTIF"),
                new TechnicienIdentityResponse(7L, "keycloak-technicien-7", "TECHNICIEN", "SUSPENDU"),
                new TechnicienIdentityResponse(7L, "keycloak-technicien-7", "ETUDIANT", "ACTIF"))) {
            when(userClient.retrieveIdentity(eq(7L), anyString())).thenReturn(invalid);
            mvc.perform(post("/api/interventions").header("Authorization", "Bearer technicien-test")
                    .contentType(MediaType.APPLICATION_JSON).content(body(7L)))
                    .andExpect(status().isForbidden());
        }
        assertThat(repository.count()).isZero();
    }

    @Test
    void technicianClaimsFreeInterventionAndPublishesStatusOnce() throws Exception {
        Intervention saved = save(null);
        mvc.perform(patch("/api/interventions/{id}/prise-en-charge", saved.getId())
                .param("technicienId", "7").header("Authorization", "Bearer technicien-test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.technicienAffecteId").value(7))
                .andExpect(jsonPath("$.statut").value("EN_COURS"));
        mvc.perform(patch("/api/interventions/{id}/prise-en-charge", saved.getId())
                .param("technicienId", "7").header("Authorization", "Bearer technicien-test"))
                .andExpect(status().isOk());
        assertThat(repository.findById(saved.getId()).orElseThrow().getDateDebut()).isNotNull();
        verify(rabbitTemplate).convertAndSend(eq("interventionQueue"), anyString());
        verifyNoMoreInteractions(rabbitTemplate);
    }

    @Test
    void technicianCannotClaimAsAnotherUserOrTakeAnAssignedIntervention() throws Exception {
        Intervention saved = save(8L);
        mvc.perform(patch("/api/interventions/{id}/prise-en-charge", saved.getId())
                .param("technicienId", "8").header("Authorization", "Bearer technicien-test"))
                .andExpect(status().isForbidden());
        mvc.perform(patch("/api/interventions/{id}/prise-en-charge", saved.getId())
                .param("technicienId", "7").header("Authorization", "Bearer technicien-test"))
                .andExpect(status().isConflict());
        assertThat(repository.findById(saved.getId()).orElseThrow().getTechnicienAffecteId()).isEqualTo(8L);
        verifyNoInteractions(rabbitTemplate);
    }

    @ParameterizedTest
    @ValueSource(strings = {"TERMINEE", "ANNULEE"})
    void rejectsClaimOfFinalIntervention(String status) throws Exception {
        Intervention saved = save(7L);
        saved.setStatut(StatutIntervention.valueOf(status));
        repository.save(saved);
        mvc.perform(patch("/api/interventions/{id}/prise-en-charge", saved.getId())
                .param("technicienId", "7").header("Authorization", "Bearer technicien-test"))
                .andExpect(status().isConflict());
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void technicianCannotDeleteOrManageCataloguesButCanChangeStatus() throws Exception {
        Intervention saved = save(7L);
        mvc.perform(delete("/api/interventions/{id}", saved.getId())
                .header("Authorization", "Bearer technicien-test")).andExpect(status().isForbidden());
        mvc.perform(post("/api/codes").header("Authorization", "Bearer technicien-test")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        when(userClient.retrieveCurrentUser("Bearer technicien-test")).thenReturn(
                new TechnicienIdentityResponse(7L, "keycloak-technicien-7", "TECHNICIEN", "ACTIF"));
        mvc.perform(patch("/api/interventions/{id}/status", saved.getId())
                .param("statut", "EN_COURS").header("Authorization", "Bearer technicien-test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statut").value("EN_COURS"));
        verify(userClient).retrieveCurrentUser("Bearer technicien-test");
        verify(rabbitTemplate).convertAndSend(eq("interventionQueue"), anyString());
    }

    @Test
    void unassignedInterventionCannotStartThroughGenericStatusEndpoint() throws Exception {
        Intervention saved = save(null);
        mvc.perform(patch("/api/interventions/{id}/status", saved.getId())
                .param("statut", "EN_COURS").header("Authorization", "Bearer responsable-test"))
                .andExpect(status().isBadRequest());
        assertThat(repository.findById(saved.getId()).orElseThrow().getStatut()).isEqualTo(StatutIntervention.PLANIFIEE);
        verifyNoInteractions(rabbitTemplate);
    }

    @Test
    void concurrentClaimsHaveExactlyOneWinner() throws Exception {
        Intervention saved = save(null);
        var executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Future<Integer> first = executor.submit(() -> claimAfterSignal(start, saved.getId(), 7L));
            Future<Integer> second = executor.submit(() -> claimAfterSignal(start, saved.getId(), 8L));
            start.countDown();
            assertThat(List.of(first.get(10, java.util.concurrent.TimeUnit.SECONDS),
                    second.get(10, java.util.concurrent.TimeUnit.SECONDS))).containsExactlyInAnyOrder(200, 409);
            assertThat(repository.findById(saved.getId()).orElseThrow().getTechnicienAffecteId()).isIn(7L, 8L);
            verify(rabbitTemplate).convertAndSend(eq("interventionQueue"), anyString());
        } finally {
            executor.shutdownNow();
        }
    }

    private int claimAfterSignal(CountDownLatch start, Long id, Long technician) throws Exception {
        start.await();
        try {
            service.prendreEnCharge(id, technician);
            return 200;
        } catch (ResponseStatusException exception) {
            return exception.getStatusCode().value();
        }
    }

    private Intervention save(Long technician) {
        Intervention value = new Intervention();
        value.setDatePlanifiee(LocalDateTime.now().plusDays(1));
        value.setDescription("Intervention de test securite");
        value.setSignalementId(42L);
        value.setEquipementId(1L);
        value.setDemandeurId(1L);
        value.setTechnicienAffecteId(technician);
        return service.addIntervention(value);
    }

    private String body(Long technician) {
        return "{\"datePlanifiee\":\"2027-01-10T10:00:00\",\"description\":\"Reparer projecteur\","
                + "\"signalementId\":42,\"equipementId\":1,\"demandeurId\":1,\"technicienAffecteId\":"
                + technician + "}";
    }
}
