package tn.esprit.campusfix.maintenance.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InterventionStatutEvent(
        String eventId,
        Long interventionId,
        Long signalementId,
        String ancienStatut,
        String nouveauStatut,
        Instant dateEvenement) {
}
