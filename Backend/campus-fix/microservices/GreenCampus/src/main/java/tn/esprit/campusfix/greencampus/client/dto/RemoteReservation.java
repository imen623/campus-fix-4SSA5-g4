package tn.esprit.campusfix.greencampus.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RemoteReservation(Long id, LocalDateTime dateDebut, LocalDateTime dateFin,
        String statut, Long eventId, List<RemoteResource> ressources) {
}
