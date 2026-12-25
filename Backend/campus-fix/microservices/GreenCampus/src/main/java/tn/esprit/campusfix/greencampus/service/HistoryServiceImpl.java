package tn.esprit.campusfix.greencampus.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.greencampus.domain.ConsumptionLine;
import tn.esprit.campusfix.greencampus.domain.DailyReport;
import tn.esprit.campusfix.greencampus.dto.response.ConsumptionLineResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportSummaryResponse;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;
import tn.esprit.campusfix.greencampus.repository.DailyReportRepository;

@Service
@RequiredArgsConstructor
public class HistoryServiceImpl implements HistoryService {
    private final DailyReportRepository repository;
    private final GreenCampusMapper mapper;

    @Override
    public Page<DailyReportSummaryResponse> list(LocalDate dateDebut, LocalDate dateFin, int page, int size) {
        if (dateDebut != null && dateFin != null && dateDebut.isAfter(dateFin)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date de debut doit preceder ou egaler la date de fin");
        }
        Pageable pageable = PageRequests.create(page, size, Sort.by("date").descending());
        Page<DailyReport> reports;
        if (dateDebut != null && dateFin != null) {
            reports = repository.findByDateBetween(dateDebut, dateFin, pageable);
        } else if (dateDebut != null) {
            reports = repository.findByDateGreaterThanEqual(dateDebut, pageable);
        } else if (dateFin != null) {
            reports = repository.findByDateLessThanEqual(dateFin, pageable);
        } else {
            reports = repository.findAll(pageable);
        }
        return reports.map(mapper::toSummaryResponse);
    }

    @Override
    public DailyReportResponse get(LocalDate date) {
        return mapper.toResponse(find(date));
    }

    @Override
    public Page<ConsumptionLineResponse> lines(LocalDate date, Long evenementId, Long salleId, Long equipementId,
            int page, int size) {
        if ((evenementId != null && evenementId <= 0) || (salleId != null && salleId <= 0)
                || (equipementId != null && equipementId <= 0)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Les identifiants de filtre doivent etre strictement positifs");
        }
        Pageable pageable = PageRequests.create(page, size,
                Sort.by(Sort.Order.asc("reservationId"), Sort.Order.asc("equipementId")));
        List<ConsumptionLine> filtered = find(date).getLignes().stream()
                .filter(line -> evenementId == null || evenementId.equals(line.evenementId()))
                .filter(line -> salleId == null || line.salleIds().contains(salleId))
                .filter(line -> equipementId == null || equipementId.equals(line.equipementId()))
                .sorted(Comparator.comparing(ConsumptionLine::reservationId).thenComparing(ConsumptionLine::equipementId))
                .toList();
        int from = (int) Math.min(pageable.getOffset(), filtered.size());
        int to = Math.min(from + size, filtered.size());
        List<ConsumptionLineResponse> content = filtered.subList(from, to).stream().map(mapper::toResponse).toList();
        return new PageImpl<>(content, pageable, filtered.size());
    }

    private DailyReport find(LocalDate date) {
        if (date == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date du bilan est obligatoire");
        }
        return repository.findById(date.toString()).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Bilan journalier introuvable pour cette date"));
    }
}
