package tn.esprit.campusfix.event.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.campusfix.event.dto.ParticipationRequest;
import tn.esprit.campusfix.event.dto.ParticipationResponse;
import tn.esprit.campusfix.event.service.ParticipationService;

import java.net.URI;
import java.util.List;

/**
 * Contrôleur REST pour la gestion des inscriptions et participations aux événements.
 */
@RestController
@RequestMapping("/api/events")
@Tag(name = "Participations", description = "Endpoints de gestion des inscriptions aux événements")
public class ParticipationController {

    private final ParticipationService participationService;

    public ParticipationController(ParticipationService participationService) {
        this.participationService = participationService;
    }

    @PostMapping("/{id}/registrations")
    @Operation(summary = "S'inscrire à un événement", description = "Inscrit un utilisateur à un événement publié dans la limite des places disponibles")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Inscription réussie",
                    content = @Content(schema = @Schema(implementation = ParticipationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Données d'inscription invalides",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Événement introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Conflit : événement non publié, capacité atteinte ou double inscription",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<ParticipationResponse> inscrire(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id,
            @Valid @RequestBody ParticipationRequest request) {
        ParticipationResponse response = participationService.inscrire(id, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{utilisateurId}")
                .buildAndExpand(response.getUtilisateurId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @DeleteMapping("/{id}/registrations/{utilisateurId}")
    @Operation(summary = "Annuler une inscription", description = "Annule la participation d'un utilisateur à un événement")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Inscription annulée avec succès"),
            @ApiResponse(responseCode = "404", description = "Événement ou participation introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> annulerInscription(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id,
            @Parameter(description = "Identifiant de l'utilisateur") @PathVariable Long utilisateurId) {
        participationService.annulerInscription(id, utilisateurId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/registrations")
    @Operation(summary = "Lister les participants d'un événement", description = "Récupère toutes les inscriptions liées à un événement")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des participants récupérée avec succès"),
            @ApiResponse(responseCode = "404", description = "Événement introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<List<ParticipationResponse>> listerParticipantsEvenement(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id) {
        List<ParticipationResponse> participations = participationService.listerParticipantsEvenement(id);
        return ResponseEntity.ok(participations);
    }

    @GetMapping("/users/{utilisateurId}/registrations")
    @Operation(summary = "Lister les participations d'un utilisateur", description = "Récupère tous les événements auxquels un utilisateur est inscrit")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des participations de l'utilisateur récupérée avec succès")
    })
    public ResponseEntity<List<ParticipationResponse>> listerParticipationsUtilisateur(
            @Parameter(description = "Identifiant de l'utilisateur") @PathVariable Long utilisateurId) {
        List<ParticipationResponse> participations = participationService.listerParticipationsUtilisateur(utilisateurId);
        return ResponseEntity.ok(participations);
    }
}
