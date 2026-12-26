package tn.esprit.campusfix.greencampus.client.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RemoteEvent(Long id, String titre, LocalDateTime dateDebut,
        LocalDateTime dateFin, Long salleId, String statut) {
}
