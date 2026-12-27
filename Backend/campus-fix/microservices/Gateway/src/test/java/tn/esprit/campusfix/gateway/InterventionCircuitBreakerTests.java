package tn.esprit.campusfix.gateway;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.client.discovery.simple.InstanceProperties;
import org.springframework.cloud.client.discovery.simple.SimpleDiscoveryProperties;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "eureka.client.enabled=false",
        "spring.cloud.loadbalancer.cache.enabled=false",
        "logging.level.org.springframework.cloud.gateway=INFO",
        "resilience4j.timelimiter.instances.interventionCB.timeoutDuration=2s"
})
class InterventionCircuitBreakerTests {

    private static final String TEST_TOKEN = "gateway-test-token";
    private static final String INTERVENTION_PATH = "/intervention/api/interventions";
    private static final AtomicInteger BACKEND_STATUS = new AtomicInteger(200);
    private static final AtomicInteger BACKEND_CALLS = new AtomicInteger();
    private static final AtomicInteger BACKEND_DELAY_MS = new AtomicInteger();
    private static final AtomicReference<String> BACKEND_PATH = new AtomicReference<>();
    private static final AtomicReference<String> BACKEND_AUTHORIZATION = new AtomicReference<>();
    private static final ExecutorService BACKEND_EXECUTOR = Executors.newCachedThreadPool();
    private static final HttpServer BACKEND = startBackend();
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();

    @LocalServerPort
    private int gatewayPort;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @Autowired
    private SimpleDiscoveryProperties discoveryProperties;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private List<InstanceProperties> interventionInstances;

    @DynamicPropertySource
    static void backendProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.intervention[0].uri",
                () -> "http://127.0.0.1:" + BACKEND.getAddress().getPort());
    }

    @BeforeEach
    void resetBackendAndCircuit() {
        // Le decodeur est simule : ces tests ne verifient pas la validation cryptographique des JWT.
        Instant now = Instant.now();
        Jwt acceptedJwt = Jwt.withTokenValue(TEST_TOKEN)
                .header("typ", "JWT")
                .subject("gateway-test-user")
                .issuer("http://localhost:8180/realms/campus-fix")
                .issuedAt(now.minusSeconds(60))
                .expiresAt(now.plusSeconds(3600))
                .audience(List.of("campusfix-api"))
                .claim("scope", "openid profile")
                .claim("realm_access", Map.of("roles", List.of("ETUDIANT")))
                .build();
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            if (!TEST_TOKEN.equals(invocation.getArgument(0, String.class))) {
                throw new BadJwtException("Token refuse par le decodeur de test");
            }
            return acceptedJwt;
        });
        if (interventionInstances == null) {
            interventionInstances = discoveryProperties.getInstances().get("intervention");
        }
        discoveryProperties.getInstances().put("intervention", interventionInstances);
        BACKEND_STATUS.set(200);
        BACKEND_DELAY_MS.set(0);
        BACKEND_CALLS.set(0);
        BACKEND_PATH.set(null);
        BACKEND_AUTHORIZATION.set(null);
        circuitBreaker().reset();
    }

    @AfterAll
    static void stopBackend() {
        BACKEND.stop(0);
        BACKEND_EXECUTOR.shutdownNow();
    }

    @Test
    void forwardsHealthyRequestsAndStripsGatewayPrefix() throws Exception {
        HttpResponse<String> response = request("GET");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("[{\"id\":1}]");
        assertThat(BACKEND_PATH.get()).isEqualTo("/api/interventions");
        assertThat(BACKEND_AUTHORIZATION.get()).isEqualTo("Bearer " + TEST_TOKEN);
        assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void rejectsMissingTokenBeforeCallingBackend() throws Exception {
        HttpResponse<String> response = sendRequest("GET", INTERVENTION_PATH, null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.headers().firstValue("WWW-Authenticate")).hasValueSatisfying(
                value -> assertThat(value).startsWith("Bearer"));
        assertThat(BACKEND_CALLS.get()).isZero();
    }

    @Test
    void rejectsInvalidTokenBeforeCallingBackend() throws Exception {
        HttpResponse<String> response = sendRequest("GET", INTERVENTION_PATH, "invalid-test-token");

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(BACKEND_CALLS.get()).isZero();
    }

    @Test
    void acceptsAuthenticatedPostWithoutCsrfToken() throws Exception {
        HttpResponse<String> response = request("POST");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(BACKEND_CALLS.get()).isEqualTo(1);
        assertThat(BACKEND_AUTHORIZATION.get()).isEqualTo("Bearer " + TEST_TOKEN);
    }

    @Test
    void exposesHealthWithoutAuthentication() throws Exception {
        HttpResponse<String> response = sendRequest("GET", "/actuator/health", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(BACKEND_CALLS.get()).isZero();
    }

    @Test
    void protectsCircuitBreakerActuatorWithoutAuthentication() throws Exception {
        HttpResponse<String> response = sendRequest("GET", "/actuator/circuitbreakers", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(BACKEND_CALLS.get()).isZero();
    }

    @Test
    void protectsDirectFallbackRequestsWithoutAuthentication() throws Exception {
        HttpResponse<String> response = sendRequest("GET", "/fallback/intervention", null);

        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(BACKEND_CALLS.get()).isZero();
    }

    @Test
    void preservesNotFoundForAuthenticatedUnknownPath() throws Exception {
        HttpResponse<String> response = get("/unknown-security-test-path");

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(BACKEND_CALLS.get()).isZero();
    }

    @Test
    void preservesBusinessErrorsWithoutOpeningCircuit() throws Exception {
        BACKEND_STATUS.set(404);

        for (int index = 0; index < 6; index++) {
            assertThat(request("GET").statusCode()).isEqualTo(404);
        }

        assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
        assertThat(circuitBreaker().getMetrics().getNumberOfFailedCalls()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 502, 503, 504})
    void returnsFallbackForServerErrors(int status) throws Exception {
        BACKEND_STATUS.set(status);

        assertFallback(request("GET"));
        // Le client HTTP peut reessayer certains GET 503 ; le circuit compte l'appel Gateway.
        assertThat(BACKEND_CALLS.get()).isPositive();
        assertThat(circuitBreaker().getMetrics().getNumberOfFailedCalls()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void fallbackPreservesSupportForWriteMethods(String method) throws Exception {
        BACKEND_STATUS.set(503);

        assertFallback(request(method));
        assertThat(BACKEND_CALLS.get()).isEqualTo(1);
    }

    @Test
    void releasesFailedResponsesSoConnectionPoolCanRecover() throws Exception {
        BACKEND_STATUS.set(500);
        for (int index = 0; index < 10; index++) {
            circuitBreaker().reset();
            assertFallback(request("GET"));
            assertThat(BACKEND_CALLS.get()).isEqualTo(index + 1);
        }

        BACKEND_STATUS.set(200);
        assertThat(request("GET").statusCode()).isEqualTo(200);
        assertThat(BACKEND_CALLS.get()).isEqualTo(11);
    }

    @Test
    void returnsFallbackWhenNoServiceInstanceIsRegistered() throws Exception {
        discoveryProperties.getInstances().put("intervention", List.of());

        try {
            assertFallback(request("GET"));
            assertThat(BACKEND_CALLS.get()).isZero();
            assertThat(circuitBreaker().getMetrics().getNumberOfFailedCalls()).isEqualTo(1);
        } finally {
            discoveryProperties.getInstances().put("intervention", interventionInstances);
        }
    }

    @Test
    void opensCircuitSkipsBackendAndRecoversThroughHalfOpen() throws Exception {
        BACKEND_STATUS.set(500);
        for (int index = 0; index < 5; index++) {
            assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);
            assertFallback(request("GET"));
        }
        assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(BACKEND_CALLS.get()).isEqualTo(5);
        int callsBeforeRejection = BACKEND_CALLS.get();

        assertFallback(request("GET"));
        assertThat(BACKEND_CALLS.get()).isEqualTo(callsBeforeRejection);
        HttpResponse<String> stateResponse = get("/actuator/circuitbreakers");
        assertThat(stateResponse.statusCode()).isEqualTo(200);
        assertThat(stateResponse.body()).contains("interventionCB").contains("OPEN");

        BACKEND_STATUS.set(200);
        // Evite une attente de 10 secondes dans le test ; le delai reel reste configure en production.
        circuitBreaker().transitionToHalfOpenState();
        assertThat(request("GET").statusCode()).isEqualTo(200);
        assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.HALF_OPEN);
        assertThat(request("GET").statusCode()).isEqualTo(200);
        assertThat(circuitBreaker().getState()).isEqualTo(CircuitBreaker.State.CLOSED);

        HttpResponse<String> events = get("/actuator/circuitbreakerevents");
        assertThat(events.statusCode()).isEqualTo(200);
        assertThat(events.body()).contains("STATE_TRANSITION").contains("State transition from OPEN to HALF_OPEN")
                .contains("State transition from HALF_OPEN to CLOSED");
    }

    @Test
    void returnsFallbackWhenBackendExceedsTimeLimit() throws Exception {
        // Initialise les clients avant de simuler une reponse lente.
        assertThat(request("GET").statusCode()).isEqualTo(200);
        BACKEND_DELAY_MS.set(3000);

        assertFallback(request("GET"));
        assertThat(circuitBreaker().getMetrics().getNumberOfFailedCalls()).isEqualTo(1);
    }

    private CircuitBreaker circuitBreaker() {
        return circuitBreakerRegistry.circuitBreaker("interventionCB");
    }

    private HttpResponse<String> request(String method) throws Exception {
        return sendRequest(method, INTERVENTION_PATH, TEST_TOKEN);
    }

    private HttpResponse<String> get(String path) throws Exception {
        return sendRequest("GET", path, TEST_TOKEN);
    }

    private HttpResponse<String> sendRequest(String method, String path, String token) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .method(method, "GET".equals(method)
                        ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString("{}"));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + gatewayPort + path);
    }

    private static void assertFallback(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(503);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                value -> assertThat(value).contains("application/json"));
        assertThat(response.body()).contains("Service Intervention temporairement indisponible")
                .contains("\"degraded\":true");
    }

    private static HttpServer startBackend() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(BACKEND_EXECUTOR);
            server.createContext("/", exchange -> {
                BACKEND_CALLS.incrementAndGet();
                BACKEND_PATH.set(exchange.getRequestURI().getPath());
                BACKEND_AUTHORIZATION.set(exchange.getRequestHeaders().getFirst("Authorization"));
                int status = BACKEND_STATUS.get();
                int delay = BACKEND_DELAY_MS.get();
                try (exchange) {
                    exchange.getRequestBody().readAllBytes();
                    if (delay > 0) {
                        try {
                            Thread.sleep(delay);
                        } catch (InterruptedException exception) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    byte[] body = "[{\"id\":1}]".getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(status, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new IllegalStateException("Impossible de demarrer le serveur HTTP de test", exception);
        }
    }
}
