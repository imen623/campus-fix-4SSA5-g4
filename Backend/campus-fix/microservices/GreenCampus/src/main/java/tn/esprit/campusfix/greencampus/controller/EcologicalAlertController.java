package tn.esprit.campusfix.greencampus.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.dto.request.TreatAlertRequest;
import tn.esprit.campusfix.greencampus.dto.response.EcologicalAlertResponse;
import tn.esprit.campusfix.greencampus.service.AlertService;

@RestController
@RequestMapping("/api/alertes")
@RequiredArgsConstructor
@Tag(name = "Alertes ecologiques", description = "Depassements des seuils normaux et suivi de leur traitement")
public class EcologicalAlertController {
    private final AlertService service;

    @GetMapping
    @Operation(summary = "Lister les alertes par date et statut")
    public Page<EcologicalAlertResponse> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) AlertStatus statut,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(date, statut, page, size);
    }

    @PatchMapping("/{id}/traiter")
    @Operation(summary = "Marquer une alerte comme traitee")
    public EcologicalAlertResponse traiter(@PathVariable String id,
            @Valid @RequestBody TreatAlertRequest request, @AuthenticationPrincipal Jwt jwt) {
        return service.traiter(id, request, jwt == null ? null : jwt.getSubject());
    }
}
