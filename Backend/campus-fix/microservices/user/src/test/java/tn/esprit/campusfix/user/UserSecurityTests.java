package tn.esprit.campusfix.user;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.campusfix.user.entities.Profil;
import tn.esprit.campusfix.user.entities.Role;
import tn.esprit.campusfix.user.entities.StatutUtilisateur;
import tn.esprit.campusfix.user.entities.Utilisateur;
import tn.esprit.campusfix.user.repository.UserRepository;
import tn.esprit.campusfix.user.service.IUserService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:user-security-tests;MODE=MySQL;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserSecurityTests {

    private static final String ADMIN_TOKEN = "user-admin-test-token";
    private static final String TECH_TOKEN = "user-technicien-test-token";
    private static final String RESPONSABLE_TOKEN = "user-responsable-test-token";
    private static final String STUDENT_TOKEN = "user-etudiant-test-token";
    private static final String UNLINKED_TOKEN = "user-unlinked-test-token";
    private static final String NO_SUBJECT_TOKEN = "user-without-subject-test-token";
    private static final String ADMIN_SUB = "38bf35b0-220e-49cf-8da0-b789b4f826b0";
    private static final String TECH_SUB = "f12b368a-8ee7-47f8-b7e7-9cd86edc8700";
    private static final String RESPONSABLE_SUB = "e9749517-a272-4faa-bbdc-cc937e31cfb4";
    private static final String STUDENT_SUB = "34d06f3c-21f4-41a9-84bc-88c232985634";
    private static final String OTHER_SUB = "d68ed71a-c77e-4994-82c6-283b9d46ad0f";
    private static final String UNLINKED_SUB = "427308a8-54eb-4255-b66e-ea51b19c9be5";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository repository;

    @Autowired
    private IUserService service;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private final Map<String, Jwt> acceptedTokens = new HashMap<>();
    private Utilisateur admin;
    private Utilisateur technicien;
    private Utilisateur responsable;
    private Utilisateur etudiant;
    private Utilisateur autre;

    @BeforeEach
    void resetDatabaseAndDecoder() {
        repository.deleteAll();
        admin = service.addUser(user("admin.fixture", ADMIN_SUB, Role.ADMIN));
        technicien = service.addUser(user("technicien.fixture", TECH_SUB, Role.TECHNICIEN));
        responsable = service.addUser(user("responsable.fixture", RESPONSABLE_SUB, Role.RESPONSABLE_MAINTENANCE));
        etudiant = service.addUser(user("etudiant.fixture", STUDENT_SUB, Role.ETUDIANT));
        autre = service.addUser(user("autre.fixture", OTHER_SUB, Role.ETUDIANT));

        // Objets Jwt de test uniquement : aucune signature ni validation cryptographique n'est testee ici.
        acceptedTokens.clear();
        acceptedTokens.put(ADMIN_TOKEN, jwt(ADMIN_TOKEN, ADMIN_SUB, "ADMIN", admin.getUsername(), admin.getEmail()));
        acceptedTokens.put(TECH_TOKEN,
                jwt(TECH_TOKEN, TECH_SUB, "TECHNICIEN", technicien.getUsername(), technicien.getEmail()));
        acceptedTokens.put(RESPONSABLE_TOKEN, jwt(RESPONSABLE_TOKEN, RESPONSABLE_SUB,
                "RESPONSABLE_MAINTENANCE", responsable.getUsername(), responsable.getEmail()));
        acceptedTokens.put(STUDENT_TOKEN,
                jwt(STUDENT_TOKEN, STUDENT_SUB, "ETUDIANT", etudiant.getUsername(), etudiant.getEmail()));
        acceptedTokens.put(UNLINKED_TOKEN,
                jwt(UNLINKED_TOKEN, UNLINKED_SUB, "ETUDIANT", "unlinked", "unlinked@campus.test"));
        acceptedTokens.put(NO_SUBJECT_TOKEN,
                jwt(NO_SUBJECT_TOKEN, null, "ETUDIANT", "without.subject", "without.subject@campus.test"));
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            Jwt result = acceptedTokens.get(invocation.getArgument(0, String.class));
            if (result == null) {
                throw new BadJwtException("Jeton refuse par le decodeur de test");
            }
            return result;
        });
    }

    @Test
    void requiresAuthenticationForReadsAndWritesWithoutChangingDatabase() throws Exception {
        long initialCount = repository.count();
        String payload = jsonMapper.writeValueAsString(user("unauthorized", "untrusted-subject", Role.ADMIN));

        mvc.perform(get("/users")).andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Bearer")));
        mvc.perform(get("/users/{id}", etudiant.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/users").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/users/{id}", etudiant.getId()).contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete("/users/{id}", etudiant.getId())).andExpect(status().isUnauthorized());

        assertThat(repository.count()).isEqualTo(initialCount);
        assertUnchanged(etudiant);
    }

    @Test
    void rejectsInvalidBearerToken() throws Exception {
        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, bearer("invalid-test-token")))
                .andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {TECH_TOKEN, RESPONSABLE_TOKEN})
    void operationalRolesCanReadOneUserButCannotListUsers(String token) throws Exception {
        mvc.perform(get("/users/{id}", autre.getId()).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(autre.getId().intValue()));
        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
    }

    @Test
    void administratorCanCreateUpdateAndDeleteUserWithStudentProfile() throws Exception {
        Utilisateur creation = user("created.student", "created-student-subject", Role.ETUDIANT);
        Profil profil = new Profil();
        profil.setNumeroEtudiant("ETU-100");
        profil.setNiveau("4eme annee");
        profil.setTelephone("+216 12345678");
        creation.setProfil(profil);
        String response = mvc.perform(post("/users").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(creation)))
                .andExpect(status().isCreated()).andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.profil.numeroEtudiant").value("ETU-100"))
                .andReturn().getResponse().getContentAsString();
        Long id = jsonMapper.readTree(response).path("id").asLong();
        assertThat(repository.findById(id)).isPresent();

        creation.setUsername("updated.student");
        creation.setEmail("updated.student@campus.test");
        profil.setNiveau("5eme annee");
        mvc.perform(put("/users/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(creation)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("updated.student"))
                .andExpect(jsonPath("$.profil.niveau").value("5eme annee"));
        assertThat(repository.findById(id).orElseThrow().getUsername()).isEqualTo("updated.student");

        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(6));
        mvc.perform(delete("/users/{id}", id).header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN)))
                .andExpect(status().isNoContent());
        assertThat(repository.findById(id)).isEmpty();
        assertThat(repository.count()).isEqualTo(5);
    }

    @Test
    void studentCanReadOwnIdButNotAnotherAccount() throws Exception {
        mvc.perform(get("/users/{id}", etudiant.getId()).header(HttpHeaders.AUTHORIZATION, bearer(STUDENT_TOKEN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.keycloakId").value(STUDENT_SUB));
        mvc.perform(get("/users/{id}", autre.getId()).header(HttpHeaders.AUTHORIZATION, bearer(STUDENT_TOKEN)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, bearer(STUDENT_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void meResolvesTheAccountFromSubject() throws Exception {
        mvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, bearer(STUDENT_TOKEN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(etudiant.getId().intValue()))
                .andExpect(jsonPath("$.keycloakId").value(STUDENT_SUB));
    }

    @Test
    void meReturnsNotFoundForUnlinkedSubjectWithoutCreatingAccount() throws Exception {
        mvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, bearer(UNLINKED_TOKEN)))
                .andExpect(status().isNotFound());
        assertThat(repository.count()).isEqualTo(5);
    }

    @Test
    void meRejectsAuthenticatedTokenWithoutSubject() throws Exception {
        mvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, bearer(NO_SUBJECT_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {STUDENT_TOKEN, TECH_TOKEN, RESPONSABLE_TOKEN})
    void nonAdministratorCannotChangeRoleIdentityOrStatusInBody(String token) throws Exception {
        Utilisateur original = switch (token) {
            case TECH_TOKEN -> technicien;
            case RESPONSABLE_TOKEN -> responsable;
            default -> etudiant;
        };
        Utilisateur forged = user("attempted.change", "another-keycloak-subject", Role.ADMIN);
        forged.setStatut(StatutUtilisateur.SUSPENDU);

        mvc.perform(put("/users/{id}", original.getId()).header(HttpHeaders.AUTHORIZATION, bearer(token))
                        .contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(forged)))
                .andExpect(status().isForbidden());

        assertUnchanged(original);
        assertThat(repository.count()).isEqualTo(5);
    }

    @Test
    void usernameAndEmailCannotReplaceSubjectOrGrantAdminAuthority() throws Exception {
        String token = "matching-name-and-email-test-token";
        acceptedTokens.put(token, jwt(token, UNLINKED_SUB, "ETUDIANT", admin.getUsername(), admin.getEmail()));

        mvc.perform(get("/users/{id}", admin.getId()).header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/users/me").header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound());
    }

    @Test
    void databaseRoleDoesNotReplaceKeycloakAuthority() throws Exception {
        etudiant.setRole(Role.ADMIN);
        repository.saveAndFlush(etudiant);

        mvc.perform(get("/users/{id}", etudiant.getId()).header(HttpHeaders.AUTHORIZATION, bearer(STUDENT_TOKEN)))
                .andExpect(status().isOk());
        mvc.perform(get("/users").header(HttpHeaders.AUTHORIZATION, bearer(STUDENT_TOKEN)))
                .andExpect(status().isForbidden());
    }

    @Test
    void preservesProfileValidationErrorForAdministrator() throws Exception {
        Utilisateur invalid = user("invalid.profile", "invalid-profile-subject", Role.TECHNICIEN);
        Profil profil = new Profil();
        profil.setNumeroEtudiant("ETU-INVALID-FOR-TECHNICIEN");
        invalid.setProfil(profil);

        mvc.perform(post("/users").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
        assertThat(repository.count()).isEqualTo(5);
    }

    @ParameterizedTest
    @ValueSource(strings = {"email", "username", "keycloakId"})
    void preservesUniqueFieldConflictForAdministrator(String field) throws Exception {
        Utilisateur duplicate = user("new.unique.user", "new-unique-subject", Role.ETUDIANT);
        switch (field) {
            case "email" -> duplicate.setEmail(etudiant.getEmail());
            case "username" -> duplicate.setUsername(etudiant.getUsername());
            case "keycloakId" -> duplicate.setKeycloakId(etudiant.getKeycloakId());
            default -> throw new IllegalArgumentException(field);
        }

        mvc.perform(post("/users").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON).content(jsonMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict());
        assertThat(repository.count()).isEqualTo(5);
    }

    @Test
    void preservesNotFoundForAdministratorReadsUpdatesAndDeletes() throws Exception {
        Long missingId = Long.MAX_VALUE;
        String payload = jsonMapper.writeValueAsString(user("missing.user", "missing-subject", Role.ETUDIANT));

        mvc.perform(get("/users/{id}", missingId).header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN)))
                .andExpect(status().isNotFound());
        mvc.perform(put("/users/{id}", missingId).header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/users/{id}", missingId).header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN)))
                .andExpect(status().isNotFound());
    }

    @Test
    void healthIsPublicWithoutInternalDetails() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void swaggerAndBearerDocumentationArePublic() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode document = jsonMapper.readTree(body);

        assertThat(document.at("/components/securitySchemes/bearerAuth/type").asText()).isEqualTo("http");
        assertThat(document.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        assertThat(document.at("/security/0").has("bearerAuth")).isTrue();
    }

    @Test
    void metricsAreForbiddenToTechnicianAndAvailableToAdministrator() throws Exception {
        mvc.perform(get("/actuator/metrics").header(HttpHeaders.AUTHORIZATION, bearer(TECH_TOKEN)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_TOKEN)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.names").isArray());
    }

    private void assertUnchanged(Utilisateur expected) {
        Utilisateur persisted = repository.findById(expected.getId()).orElseThrow();
        assertThat(persisted.getUsername()).isEqualTo(expected.getUsername());
        assertThat(persisted.getEmail()).isEqualTo(expected.getEmail());
        assertThat(persisted.getKeycloakId()).isEqualTo(expected.getKeycloakId());
        assertThat(persisted.getRole()).isEqualTo(expected.getRole());
        assertThat(persisted.getStatut()).isEqualTo(expected.getStatut());
    }

    private Utilisateur user(String username, String keycloakId, Role role) {
        Utilisateur result = new Utilisateur();
        result.setUsername(username);
        result.setEmail(username + "@campus.test");
        result.setPrenom("Campus");
        result.setNom("Fixture");
        result.setKeycloakId(keycloakId);
        result.setRole(role);
        result.setStatut(StatutUtilisateur.ACTIF);
        return result;
    }

    private Jwt jwt(String token, String subject, String role, String username, String email) {
        Instant now = Instant.now();
        Jwt.Builder builder = Jwt.withTokenValue(token).header("typ", "JWT")
                .issuer("http://localhost:8180/realms/campus-fix")
                .audience(List.of("campusfix-api"))
                .issuedAt(now.minusSeconds(60)).expiresAt(now.plusSeconds(3600))
                .claim("preferred_username", username).claim("email", email)
                .claim("realm_access", Map.of("roles", List.of(role)));
        if (subject != null) {
            builder.subject(subject);
        }
        return builder.build();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
