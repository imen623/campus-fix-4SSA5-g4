package tn.esprit.campusfix.greencampus.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record DailyReportSummaryResponse(
        String id,
        LocalDate date,
        Instant importeLe,
        String importePar,
        String origineDonnees,
        int nombreLignes,
        BigDecimal totalConsommationKwh,
        BigDecimal totalSeuilKwh,
        int nbAlertes) {
}
