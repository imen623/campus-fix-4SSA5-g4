package tn.esprit.campusfix.greencampus.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tn.esprit.campusfix.greencampus.csv.EnergyCsvCodec;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportResponse;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;
import tn.esprit.campusfix.greencampus.service.DailyCsvService;

@RestController
@RequestMapping("/api/bilans-journaliers")
@Tag(name = "CSV journalier", description = "Donnees metier Event/Room reelles, consommations exclusivement simulees")
public class DailyCsvController {
    private final DailyCsvService service;
    private final GreenCampusMapper mapper;

    public DailyCsvController(DailyCsvService service, GreenCampusMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    @GetMapping(value = "/csv", produces = "text/csv")
    @Operation(summary = "Generer le CSV d'une journee passee (hier par defaut)",
            description = "Un fichier pour tous les evenements et equipements explicitement reserves. "
                    + "Le seuil horaire de chaque categorie est multiplie par la duree comprise dans la journee. "
                    + "Les consommations sont simulees et reproductibles. La date utilise Africa/Tunis.")
    public ResponseEntity<byte[]> generate(
            @Parameter(description = "Date ISO anterieure a aujourd'hui ; hier par defaut", example = "2026-12-20")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = service.resolveDate(date);
        byte[] file = service.generate(day);
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("greencampus-" + day + "-simule.csv").build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(file);
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Importer et analyser le CSV journalier",
            description = "CSV UTF-8 de 2 Mo maximum, 10000 lignes maximum. En-tete exact : "
                    + "date,evenementId,reservationId,equipementId,categorie,debut,fin,dureeHeures,"
                    + "consommationSimuleeKwh,seuilNormalKwh,origine. Origine obligatoire : SIMULEE. "
                    + "Les identifiants, periodes et seuils sont controles avec les donnees sources. "
                    + "Un reimport identique est sans effet ; un fichier different pour une journee deja analysee est refuse (409).")
    public DailyReportResponse importCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal Jwt jwt) {
        if (file.getSize() > EnergyCsvCodec.MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Le fichier CSV doit faire au maximum 2 Mo.");
        }
        try {
            return mapper.toResponse(service.importCsv(date, file.getBytes(), jwt == null ? null : jwt.getSubject()));
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier CSV importe.");
        }
    }
}
