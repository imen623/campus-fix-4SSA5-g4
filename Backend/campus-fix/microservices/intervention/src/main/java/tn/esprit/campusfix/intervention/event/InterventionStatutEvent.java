package tn.esprit.campusfix.intervention.event;

import java.time.Instant;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;

public record InterventionStatutEvent(
        String eventId,
        Long interventionId,
        Long signalementId,
        StatutIntervention ancienStatut,
        StatutIntervention nouveauStatut,
        Instant dateEvenement) {
}
