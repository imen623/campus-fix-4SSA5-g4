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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.campusfix.event.dto.EvenementRequest;
import tn.esprit.campusfix.event.dto.EvenementResponse;
import tn.esprit.campusfix.event.entity.StatutEvenement;
import tn.esprit.campusfix.event.service.EvenementService;

import java.net.URI;
import java.util.List;

/**
 * Contrôleur REST pour la gestion des événements.
 */
@RestController
@RequestMapping("/api/events")
@Tag(name = "Événements", description = "Endpoints de gestion du cycle de vie des événements")
public class EvenementController {

    private final EvenementService evenementService;

    public EvenementController(EvenementService evenementService) {
        this.evenementService = evenementService;
    }

    @PostMapping
    @Operation(summary = "Créer un événement", description = "Crée un nouvel événement au statut BROUILLON et réserve la salle associée")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Événement créé avec succès",
                    content = @Content(schema = @Schema(implementation = EvenementResponse.class))),
            @ApiResponse(responseCode = "400", description = "Données invalides ou salle introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "503", description = "Service de reservation de salle indisponible",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EvenementResponse> creerEvenement(@Valid @RequestBody EvenementRequest request) {
        EvenementResponse response = evenementService.creerEvenement(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.getId())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    @Operation(summary = "Lister les événements", description = "Récupère la liste des événements avec un filtre optionnel par statut")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Liste des événements récupérée avec succès")
    })
    public ResponseEntity<List<EvenementResponse>> listerEvenements(
            @Parameter(description = "Statut de l'événement pour filtrer")
            @RequestParam(required = false) StatutEvenement statut) {
        List<EvenementResponse> events = evenementService.listerEvenements(statut);
        return ResponseEntity.ok(events);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un événement par ID", description = "Récupère les détails d'un événement")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Événement trouvé",
                    content = @Content(schema = @Schema(implementation = EvenementResponse.class))),
            @ApiResponse(responseCode = "404", description = "Événement introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EvenementResponse> obtenirEvenementParId(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id) {
        EvenementResponse response = evenementService.trouverParId(id);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un événement", description = "Modifie les informations d'un événement existant non terminé ni annulé")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Événement modifié avec succès",
                    content = @Content(schema = @Schema(implementation = EvenementResponse.class))),
            @ApiResponse(responseCode = "400", description = "Données de modification invalides",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Événement introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Événement au statut TERMINE ou ANNULE non modifiable, ou nouvelle salle indisponible",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "503", description = "Service de reservation de salle indisponible",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EvenementResponse> modifierEvenement(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id,
            @Valid @RequestBody EvenementRequest request) {
        EvenementResponse response = evenementService.modifierEvenement(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un événement", description = "Supprime définitivement un événement et libère la salle réservée")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Événement supprimé avec succès"),
            @ApiResponse(responseCode = "404", description = "Événement introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "503", description = "Service de reservation de salle indisponible",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<Void> supprimerEvenement(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id) {
        evenementService.supprimerEvenement(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/publish")
    @Operation(summary = "Publier un événement", description = "Fait passer le statut d'un événement à PUBLIE")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Événement publié avec succès",
                    content = @Content(schema = @Schema(implementation = EvenementResponse.class))),
            @ApiResponse(responseCode = "404", description = "Événement introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Conflit : statut actuel incompatible pour la publication",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EvenementResponse> publierEvenement(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id) {
        EvenementResponse response = evenementService.publierEvenement(id);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Annuler un événement", description = "Fait passer le statut d'un événement à ANNULE")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Événement annulé avec succès",
                    content = @Content(schema = @Schema(implementation = EvenementResponse.class))),
            @ApiResponse(responseCode = "404", description = "Événement introuvable",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Conflit : événement déjà terminé",
                    content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ResponseEntity<EvenementResponse> annulerEvenement(
            @Parameter(description = "Identifiant de l'événement") @PathVariable Long id) {
        EvenementResponse response = evenementService.annulerEvenement(id);
        return ResponseEntity.ok(response);
    }
}
