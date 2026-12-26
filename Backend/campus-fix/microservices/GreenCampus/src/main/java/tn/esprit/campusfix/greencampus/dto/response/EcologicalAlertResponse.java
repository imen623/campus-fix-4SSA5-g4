package tn.esprit.campusfix.greencampus.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;

public record EcologicalAlertResponse(
        String id,
        String bilanId,
        LocalDate date,
        Long evenementId,
        Long reservationId,
        Long equipementId,
        String equipementNom,
        BigDecimal consommationSimuleeKwh,
        BigDecimal seuilNormalKwh,
        BigDecimal depassementKwh,
        AlertStatus statut,
        String commentaire,
        Instant creeLe,
        Instant traiteeLe,
        String traiteePar) {
}
