package tn.esprit.campusfix.greencampus.client;

import feign.FeignException;
import feign.RetryableException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.greencampus.client.dto.RemoteEvent;
import tn.esprit.campusfix.greencampus.client.dto.RemoteReservation;
import tn.esprit.campusfix.greencampus.exception.ApiException;

@Service
public class CampusDataProvider {

    private final EventClient eventClient;
    private final RoomResourceClient roomResourceClient;

    public CampusDataProvider(EventClient eventClient, RoomResourceClient roomResourceClient) {
        this.eventClient = eventClient;
        this.roomResourceClient = roomResourceClient;
    }

    public CampusDataSnapshot load() {
        try {
            List<RemoteEvent> events = eventClient.findAll();
            List<RemoteReservation> reservations = roomResourceClient.findByStatut("CONFIRMEE");
            if (events == null || reservations == null || events.stream().anyMatch(value -> value == null)
                    || reservations.stream().anyMatch(value -> value == null)) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "Réponse incomplète des services Event ou Room Resource");
            }
            return new CampusDataSnapshot(events, reservations);
        } catch (RetryableException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Les données Event ou Room Resource sont temporairement indisponibles");
        } catch (FeignException exception) {
            if (exception.status() == 503 || exception.status() == 504 || exception.status() < 0) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "Les données Event ou Room Resource sont temporairement indisponibles");
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "Impossible de consulter les données Event ou Room Resource");
        }
    }
}
