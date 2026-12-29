package tn.esprit.campusfix.roomresource;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "room-resource.security.enabled=true")
class RoomResourceApiTest {

    @LocalServerPort
    private int port;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void tokens() {
        when(jwtDecoder.decode(anyString())).thenAnswer(invocation -> {
            String name = invocation.getArgument(0);
            String role = name.equals("admin") ? "ADMIN" : "ETUDIANT";
            return Jwt.withTokenValue(name).header("alg", "none").subject(name)
                    .claim("realm_access", Map.of("roles", List.of(role))).build();
        });
    }

    private HttpResponse<String> call(String method, String path, String token, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String id(HttpResponse<String> response) {
        Matcher matcher = Pattern.compile("\"id\":(\\d+)").matcher(response.body());
        assertTrue(matcher.find(), response.body());
        return matcher.group(1);
    }

    @Test
    void securityOwnershipUpdateAndErrors() throws Exception {
        String room = "{\"nom\":\"A1\",\"type\":\"SALLE\",\"categorie\":\"Cours\",\"localisation\":\"Bloc A\",\"capacite\":30}";
        assertEquals(401, call("GET", "/api/ressources", null, null).statusCode());
        assertEquals(403, call("POST", "/api/ressources", "alice", room).statusCode());
        HttpResponse<String> created = call("POST", "/api/ressources", "admin", room);
        assertEquals(201, created.statusCode(), created.body());
        String roomId = id(created);
        assertTrue(created.headers().firstValue("Location").orElse("").endsWith("/api/ressources/" + roomId));

        String booking = "{\"dateDebut\":\"2030-01-10T09:00:00\",\"dateFin\":\"2030-01-10T10:00:00\","
                + "\"motif\":\"TD\",\"userId\":1,\"ressourceIds\":[" + roomId + "]}";
        HttpResponse<String> reservation = call("POST", "/api/reservations", "alice", booking);
        assertEquals(201, reservation.statusCode(), reservation.body());
        String path = "/api/reservations/" + reservation.body().replaceAll("^\\{.*?\"id\":(\\d+).*$", "$1");

        assertEquals(403, call("PATCH", path + "/statut", "alice", "{\"statut\":\"CONFIRMEE\"}").statusCode());
        assertEquals(403, call("DELETE", "/api/ressources/" + roomId, "alice", null).statusCode());
        assertEquals(403, call("PUT", path, "bob", booking).statusCode());
        assertEquals(403, call("DELETE", path, "bob", null).statusCode());
        HttpResponse<String> updated = call("PUT", path, "alice", booking.replace("TD", "TP"));
        assertEquals(200, updated.statusCode(), updated.body());
        assertTrue(updated.body().contains("\"motif\":\"TP\""), updated.body());

        HttpResponse<String> automatic = call("POST", "/api/reservations", "bob", booking.replace("\"userId\":1,", ""));
        assertEquals(201, automatic.statusCode(), automatic.body());
        assertTrue(automatic.body().contains("\"userId\":0") && automatic.body().contains("\"mine\":true"), automatic.body());
        String mine = call("GET", "/api/reservations/mine", "bob", null).body();
        assertTrue(mine.contains("\"motif\":\"TD\"") && !mine.contains("\"motif\":\"TP\""), mine);

        HttpResponse<String> blocked = call("DELETE", "/api/ressources/" + roomId, "admin", null);
        assertEquals(409, blocked.statusCode(), blocked.body());
        assertTrue(blocked.headers().firstValue("Content-Type").orElse("").startsWith("application/problem+json"));
        assertTrue(blocked.body().contains("\"detail\"") && blocked.body().contains("\"message\""), blocked.body());

        HttpResponse<String> invalid = call("POST", "/api/ressources", "admin", "{}");
        assertEquals(400, invalid.statusCode());
        assertTrue(invalid.body().contains("\"validationErrors\""), invalid.body());
        assertEquals(405, call("PATCH", "/api/ressources", "admin", null).statusCode());

        assertEquals(204, call("DELETE", path, "alice", null).statusCode());
        assertEquals(409, call("PUT", path, "alice", booking).statusCode());

        String docs = call("GET", "/v3/api-docs", null, null).body();
        assertTrue(docs.contains("\"401\"") && docs.contains("\"put\""));
    }
}
