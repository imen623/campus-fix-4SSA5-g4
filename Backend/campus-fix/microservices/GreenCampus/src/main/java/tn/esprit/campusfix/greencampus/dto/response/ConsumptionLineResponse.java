package tn.esprit.campusfix.greencampus.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ConsumptionLineResponse(
        Long evenementId,
        String evenementTitre,
        Long reservationId,
        Long equipementId,
        String equipementNom,
        String categorie,
        List<Long> salleIds,
        LocalDateTime debut,
        LocalDateTime fin,
        BigDecimal dureeHeures,
        BigDecimal consommationSimuleeKwh,
        BigDecimal seuilNormalKwh,
        boolean depassement) {
}
