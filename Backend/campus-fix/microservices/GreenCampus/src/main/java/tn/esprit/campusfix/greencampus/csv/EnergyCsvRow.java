package tn.esprit.campusfix.greencampus.csv;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record EnergyCsvRow(
        LocalDate date,
        Long evenementId,
        Long reservationId,
        Long equipementId,
        String categorie,
        LocalDateTime debut,
        LocalDateTime fin,
        BigDecimal dureeHeures,
        BigDecimal consommationSimuleeKwh,
        BigDecimal seuilNormalKwh,
        String origine) {
    public String key() {
        return reservationId + ":" + equipementId;
    }
}
