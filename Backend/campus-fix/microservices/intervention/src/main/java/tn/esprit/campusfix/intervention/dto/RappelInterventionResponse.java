package tn.esprit.campusfix.intervention.dto;

import java.time.LocalDateTime;

public record RappelInterventionResponse(Long interventionId, String description,
        Long signalementId, LocalDateTime datePlanifiee) {
}
