package tn.esprit.campusfix.greencampus.service;

import java.time.LocalDate;
import org.springframework.data.domain.Page;
import tn.esprit.campusfix.greencampus.dto.response.ConsumptionLineResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportSummaryResponse;

public interface HistoryService {
    Page<DailyReportSummaryResponse> list(LocalDate dateDebut, LocalDate dateFin, int page, int size);
    DailyReportResponse get(LocalDate date);
    Page<ConsumptionLineResponse> lines(LocalDate date, Long evenementId, Long salleId, Long equipementId,
            int page, int size);
}
