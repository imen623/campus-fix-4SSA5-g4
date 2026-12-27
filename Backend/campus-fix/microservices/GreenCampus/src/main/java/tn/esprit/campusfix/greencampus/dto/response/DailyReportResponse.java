package tn.esprit.campusfix.greencampus.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DailyReportResponse(
        String id,
        LocalDate date,
        Instant importeLe,
        String importePar,
        String origineDonnees,
        List<ConsumptionLineResponse> lignes,
        BigDecimal totalConsommationKwh,
        BigDecimal totalSeuilKwh,
        int nbAlertes) {
}
