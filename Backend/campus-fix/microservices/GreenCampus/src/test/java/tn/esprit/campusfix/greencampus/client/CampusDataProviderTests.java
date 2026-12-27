package tn.esprit.campusfix.greencampus.client;

import feign.FeignException;
import feign.Request;
import feign.Response;
import feign.RetryableException;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import tn.esprit.campusfix.greencampus.client.dto.RemoteEvent;
import tn.esprit.campusfix.greencampus.client.dto.RemoteReservation;
import tn.esprit.campusfix.greencampus.client.dto.RemoteResource;
import tn.esprit.campusfix.greencampus.exception.ApiException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CampusDataProviderTests {

    private EventClient eventClient;
    private RoomResourceClient roomResourceClient;
    private CampusDataProvider provider;

    @BeforeEach
    void setUp() {
        eventClient = mock(EventClient.class);
        roomResourceClient = mock(RoomResourceClient.class);
        provider = new CampusDataProvider(eventClient, roomResourceClient);
    }

    @Test
    void loadsTheTwoSourcesOnceAndOnlyRequestsConfirmedReservations() {
        LocalDateTime start = LocalDateTime.of(2027, 1, 10, 10, 0);
        RemoteEvent event = new RemoteEvent(5L, "Atelier", start, start.plusHours(2), 7L, "PLANIFIE");
        RemoteResource resource = new RemoteResource(7L, "Salle A", "SALLE", "SALLE");
        RemoteReservation reservation = new RemoteReservation(9L, start, start.plusHours(2),
                "CONFIRMEE", 5L, List.of(resource));
        List<RemoteEvent> events = new ArrayList<>(List.of(event));
        when(eventClient.findAll()).thenReturn(events);
        when(roomResourceClient.findByStatut("CONFIRMEE")).thenReturn(List.of(reservation));

        CampusDataSnapshot snapshot = provider.load();
        events.clear();

        assertThat(snapshot.events()).containsExactly(event);
        assertThat(snapshot.reservations()).containsExactly(reservation);
        var calls = inOrder(eventClient, roomResourceClient);
        calls.verify(eventClient).findAll();
        calls.verify(roomResourceClient).findByStatut("CONFIRMEE");
        calls.verifyNoMoreInteractions();
    }

    @Test
    void acceptsActuallyEmptyRemoteData() {
        when(eventClient.findAll()).thenReturn(List.of());
        when(roomResourceClient.findByStatut("CONFIRMEE")).thenReturn(List.of());

        assertThat(provider.load()).isEqualTo(new CampusDataSnapshot(List.of(), List.of()));
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 404, 500})
    void reportsRemoteRefusalsAsBadGatewayInsteadOfAnEmptySnapshot(int status) {
        when(eventClient.findAll()).thenThrow(remoteFailure(status));

        assertStatus(HttpStatus.BAD_GATEWAY);

        verifyNoInteractions(roomResourceClient);
    }

    @ParameterizedTest
    @ValueSource(ints = {503, 504})
    void reportsUnavailableSourcesAsServiceUnavailable(int status) {
        when(eventClient.findAll()).thenReturn(List.of());
        when(roomResourceClient.findByStatut("CONFIRMEE")).thenThrow(remoteFailure(status));

        assertStatus(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void reportsNetworkFailureWithoutReturningPartialData() {
        when(eventClient.findAll()).thenReturn(List.of());
        when(roomResourceClient.findByStatut("CONFIRMEE")).thenThrow(new RetryableException(-1,
                "test timeout", Request.HttpMethod.GET, new SocketTimeoutException("test timeout"),
                (Long) null, request()));

        assertStatus(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void rejectsNullResponses() {
        when(eventClient.findAll()).thenReturn(null);
        when(roomResourceClient.findByStatut("CONFIRMEE")).thenReturn(List.of());

        assertStatus(HttpStatus.BAD_GATEWAY);
    }

    @Test
    void rejectsNullRecordsInRemoteResponses() {
        List<RemoteEvent> malformed = new ArrayList<>();
        malformed.add(null);
        when(eventClient.findAll()).thenReturn(malformed);
        when(roomResourceClient.findByStatut("CONFIRMEE")).thenReturn(List.of());

        assertStatus(HttpStatus.BAD_GATEWAY);
    }

    private void assertStatus(HttpStatus status) {
        assertThatThrownBy(provider::load).isInstanceOfSatisfying(ApiException.class,
                exception -> assertThat(exception.getStatus()).isEqualTo(status));
    }

    private FeignException remoteFailure(int status) {
        return FeignException.errorStatus("remoteData", Response.builder().status(status)
                .reason("test remote failure").request(request()).headers(Map.of()).build());
    }

    private Request request() {
        return Request.create(Request.HttpMethod.GET, "http://remote.test/api/data", Map.of(),
                (byte[]) null, StandardCharsets.UTF_8, null);
    }
}
