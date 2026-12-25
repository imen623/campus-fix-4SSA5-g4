package tn.esprit.campusfix.greencampus.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.campusfix.greencampus.dto.response.ConsumptionLineResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportSummaryResponse;
import tn.esprit.campusfix.greencampus.service.HistoryService;

@RestController
@RequestMapping("/api/bilans-journaliers")
@RequiredArgsConstructor
@Tag(name = "Historique des bilans", description = "Bilans journaliers importes, avec consommations simulees")
public class DailyReportController {
    private final HistoryService service;

    @GetMapping
    @Operation(summary = "Lister les bilans, avec des bornes de date inclusives")
    public Page<DailyReportSummaryResponse> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateDebut,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFin,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(dateDebut, dateFin, page, size);
    }

    @GetMapping("/{date}")
    @Operation(summary = "Consulter le detail d'un bilan journalier")
    public DailyReportResponse get(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.get(date);
    }

    @GetMapping("/{date}/lignes")
    @Operation(summary = "Consulter les lignes d'un bilan avec filtres et pagination",
            description = "Filtres cumulables par evenement, salle et equipement. "
                    + "La salle correspond a une salle presente dans la meme reservation.")
    public Page<ConsumptionLineResponse> lines(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long evenementId,
            @RequestParam(required = false) Long salleId,
            @RequestParam(required = false) Long equipementId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.lines(date, evenementId, salleId, equipementId, page, size);
    }
}
