package tn.esprit.campusfix.gateway;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.Filter;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import tn.esprit.campusfix.gateway.config.GatewayOAuth2ClientConfiguration;
import tn.esprit.campusfix.gateway.config.SecurityConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifies the actual security chains without starting discovery, an IdP or backend services. */
@SpringJUnitWebConfig(GatewaySecurityTests.SecurityTestConfiguration.class)
@TestPropertySource(properties = {
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/campus-fix",
        "gateway.security.keycloak-backchannel-uri=http://localhost:8180/realms/campus-fix"
})
class GatewaySecurityTests {

    @Autowired private WebApplicationContext context;
    @Autowired private JwtDecoder jwtDecoder;
    @Autowired private BoundaryController boundaryController;
    @Autowired @Qualifier("springSecurityFilterChain") private Filter securityFilterChain;

    private MockMvc mvc;

    @BeforeEach
    void prepareSecurityBoundary() {
        SecurityContextHolder.clearContext();
        boundaryController.calls.set(0);
        reset(jwtDecoder);
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> switch (invocation.getArgument(0, String.class)) {
            case "admin-token" -> token("admin-token", "ADMIN");
            case "technician-token" -> token("technician-token", "TECHNICIEN");
            case "manager-token" -> token("manager-token", "RESPONSABLE_MAINTENANCE");
            case "student-token" -> token("student-token", "ETUDIANT");
            default -> throw new BadJwtException("Rejected test token");
        });
        mvc = MockMvcBuilders.webAppContextSetup(context).addFilters(securityFilterChain).build();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/swagger-ui.html", "/swagger-ui/index.html", "/swagger-ui/swagger-initializer.js",
            "/v3/api-docs", "/v3/api-docs/swagger-config", "/gateway-docs/", "/gateway-docs/index.html",
            "/user/v3/api-docs", "/user/v3/api-docs/swagger-config",
            "/intervention/v3/api-docs", "/intervention/v3/api-docs/swagger-config",
            "/lost-found/v3/api-docs", "/lost-found/v3/api-docs/swagger-config",
            "/event/v3/api-docs", "/event/v3/api-docs/swagger-config",
            "/training-workshop/v3/api-docs", "/training-workshop/v3/api-docs/swagger-config",
            "/room-resource/v3/api-docs", "/room-resource/v3/api-docs/swagger-config",
            "/maintenance/v3/api-docs", "/maintenance/v3/api-docs/swagger-config",
            "/greencampus/v3/api-docs", "/greencampus/v3/api-docs/swagger-config"
    })
    void anonymousDocumentationRequestsStartOAuth2Login(String path) throws Exception {
        MvcResult response = mvc.perform(get(path)).andExpect(status().isFound()).andReturn();

        assertThat(URI.create(response.getResponse().getRedirectedUrl()).getPath())
                .isEqualTo("/oauth2/authorization/keycloak");
        assertThat(boundaryController.calls.get()).isZero();
    }

    @Test
    void oauth2AuthorizationUsesPublicClientAndPkceWithoutContactingIdentityProvider() throws Exception {
        MvcResult response = mvc.perform(get("/oauth2/authorization/keycloak")
                        .with(request -> { request.setServerPort(8089); return request; }))
                .andExpect(status().isFound()).andReturn();
        URI authorization = URI.create(response.getResponse().getRedirectedUrl());

        assertThat(authorization.getScheme()).isEqualTo("http");
        assertThat(authorization.getHost()).isEqualTo("localhost");
        assertThat(authorization.getPort()).isEqualTo(8180);
        assertThat(authorization.getPath()).isEqualTo("/realms/campus-fix/protocol/openid-connect/auth");
        assertThat(authorization.getRawQuery())
                .contains("response_type=code", "client_id=campusfix-gateway", "code_challenge=",
                        "code_challenge_method=S256", "state=", "redirect_uri=");
        assertThat(response.getRequest().getSession(false)).isNotNull();
        assertThat(boundaryController.calls.get()).isZero();
    }

    @Test
    void anonymousDocumentationSessionEndpointReturns401WithoutRedirect() throws Exception {
        mvc.perform(get("/gateway-docs/session")).andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION));
        assertThat(boundaryController.calls.get()).isZero();
    }

    @Test
    void documentationAcceptsAnAuthenticatedOAuth2Session() throws Exception {
        mvc.perform(get("/swagger-ui/index.html").session(documentationSession()))
                .andExpect(status().isOk()).andExpect(content().string("boundary reached"));
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @Test
    void serviceDocumentationAlsoAcceptsAValidBearerToken() throws Exception {
        mvc.perform(get("/intervention/v3/api-docs").header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/intervention/api/interventions", "/greencampus/api/bilans",
            "/user/users/me", "/actuator/info", "/fallback/intervention"})
    void protectedApiRequiresBearerAuthenticationBeforeReachingEndpoint(String path) throws Exception {
        mvc.perform(get(path)).andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, org.hamcrest.Matchers.startsWith("Bearer")))
                .andExpect(header().doesNotExist(HttpHeaders.LOCATION));
        assertThat(boundaryController.calls.get()).isZero();
    }

    @Test
    void invalidBearerIsRejectedBeforeReachingEndpoint() throws Exception {
        mvc.perform(get("/intervention/api/interventions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
        assertThat(boundaryController.calls.get()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/intervention/api/interventions", "/greencampus/api/bilans", "/actuator/info"})
    void wrongRealmRoleReturns403BeforeReachingEndpoint(String path) throws Exception {
        mvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());
        assertThat(boundaryController.calls.get()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"technician-token", "manager-token", "admin-token"})
    void interventionAcceptsItsThreeOperationalRoles(String token) throws Exception {
        mvc.perform(get("/intervention/api/interventions").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"manager-token", "admin-token"})
    void greenCampusAcceptsManagerAndAdministrator(String token) throws Exception {
        mvc.perform(get("/greencampus/api/bilans").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @Test
    void greenCampusRefusesTechnicianRole() throws Exception {
        mvc.perform(get("/greencampus/api/bilans").header(HttpHeaders.AUTHORIZATION, "Bearer technician-token"))
                .andExpect(status().isForbidden());
        assertThat(boundaryController.calls.get()).isZero();
    }

    @Test
    void userRouteLeavesGranularAuthorizationToItsBackend() throws Exception {
        mvc.perform(get("/user/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @Test
    void bearerWriteDoesNotRequireDocumentationCsrfToken() throws Exception {
        mvc.perform(post("/intervention/api/interventions")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer technician-token")
                        .contentType("application/json").content("{}"))
                .andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @Test
    void onlyAdministratorCanReadNonHealthActuatorEndpoints() throws Exception {
        mvc.perform(get("/actuator/info").header(HttpHeaders.AUTHORIZATION, "Bearer technician-token"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/actuator/info").header(HttpHeaders.AUTHORIZATION, "Bearer admin-token"))
                .andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @Test
    void healthRemainsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/intervention/api/interventions", "/greencampus/api/bilans",
            "/user/users/me", "/actuator/info", "/fallback/intervention"})
    void documentationOAuth2SessionCannotAuthenticateAnyApiWithoutBearer(String path) throws Exception {
        mvc.perform(get(path).session(documentationSession()))
                .andExpect(status().isUnauthorized()).andExpect(header().doesNotExist(HttpHeaders.LOCATION));
        assertThat(boundaryController.calls.get()).isZero();
    }

    @Test
    void bearerRoleOverridesTheAdministratorDocumentationSession() throws Exception {
        mvc.perform(get("/intervention/api/interventions").session(documentationSession())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer student-token"))
                .andExpect(status().isForbidden());
        assertThat(boundaryController.calls.get()).isZero();
    }

    @ParameterizedTest
    @EnumSource(value = DispatcherType.class, names = {"FORWARD", "ERROR"})
    void internalFallbackDispatchesRemainAvailable(DispatcherType dispatcherType) throws Exception {
        mvc.perform(get("/fallback/intervention").with(request -> { request.setDispatcherType(dispatcherType); return request; })).andExpect(status().isOk());
        assertThat(boundaryController.calls.get()).isEqualTo(1);
    }

    private MockHttpSession documentationSession() {
        Instant now = Instant.now();
        OidcIdToken idToken = new OidcIdToken("documentation-id-token", now.minusSeconds(60), now.plusSeconds(3600),
                Map.of("sub", "documentation-administrator", "preferred_username", "documentation-admin"));
        DefaultOidcUser principal = new DefaultOidcUser(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
                idToken, "preferred_username");
        OAuth2AuthenticationToken authentication = new OAuth2AuthenticationToken(principal,
                principal.getAuthorities(), "keycloak");
        MockHttpSession session = new MockHttpSession(context.getServletContext());
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(authentication));
        return session;
    }

    private static Jwt token(String value, String role) {
        Instant now = Instant.now();
        return Jwt.withTokenValue(value).header("alg", "RS256").subject("user-" + role)
                .issuedAt(now.minusSeconds(60)).expiresAt(now.plusSeconds(3600))
                .issuer("http://localhost:8180/realms/campus-fix").audience(List.of("campusfix-api"))
                .claim("realm_access", Map.of("roles", List.of(role))).build();
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, GatewayOAuth2ClientConfiguration.class})
    static class SecurityTestConfiguration {
        @Bean JwtDecoder jwtDecoder() { return mock(JwtDecoder.class); }
        @Bean BoundaryController boundaryController() { return new BoundaryController(); }
    }

    @RestController
    static class BoundaryController {
        private final AtomicInteger calls = new AtomicInteger();

        @GetMapping({"/intervention/api/interventions", "/greencampus/api/bilans", "/user/users/me",
                "/actuator/health", "/actuator/info", "/fallback/intervention", "/swagger-ui/index.html",
                "/intervention/v3/api-docs", "/gateway-docs/session"})
        String getBoundary() {
            calls.incrementAndGet();
            return "boundary reached";
        }

        @PostMapping("/intervention/api/interventions")
        String writeBoundary() {
            calls.incrementAndGet();
            return "boundary reached";
        }
    }
}
