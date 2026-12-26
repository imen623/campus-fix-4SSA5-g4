package tn.esprit.campusfix.intervention.control;

import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.service.InterventionService;
import tn.esprit.campusfix.intervention.dto.TechnicienResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/interventions")
@AllArgsConstructor
@Tag(name = "Gestion Intervention", description = "Planification, suivi et affectation des interventions")
public class InterventionRestController {
    private final InterventionService service;

    @Operation(summary = "Recuperer toutes les interventions")
    @GetMapping
    public List<Intervention> retrieveAll() {
        return service.retrieveAllInterventions();
    }

    @Operation(summary = "Recuperer une intervention par son identifiant")
    @ApiResponse(responseCode = "200", description = "Intervention trouvee")
    @ApiResponse(responseCode = "404", description = "Intervention introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(type = "object")))
    @GetMapping("/{id}")
    public Intervention retrieve(@PathVariable Long id) {
        return service.retrieveIntervention(id);
    }

    @Operation(summary = "Recuperer le nom et l'email du technicien d'une intervention",
            description = "Lit technicienAffecteId dans Intervention, puis appelle le microservice User via Eureka.")
    @ApiResponse(responseCode = "200", description = "Informations du technicien")
    @ApiResponse(responseCode = "404", description = "Intervention ou technicien introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(type = "object")))
    @ApiResponse(responseCode = "503", description = "Service User indisponible",
            content = @Content(mediaType = "application/json", schema = @Schema(type = "object")))
    @ApiResponse(responseCode = "502", description = "Erreur de communication avec User",
            content = @Content(mediaType = "application/json", schema = @Schema(type = "object")))
    @GetMapping("/{id}/technicien")
    public TechnicienResponse retrieveTechnicien(@PathVariable Long id) {
        return service.retrieveTechnicien(id);
    }

    @Operation(summary = "Ajouter une intervention")
    @ApiResponse(responseCode = "201", description = "Intervention creee")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Intervention add(@RequestBody Intervention valeur) {
        return service.addIntervention(valeur);
    }

    @Operation(summary = "Modifier une intervention")
    @PutMapping("/{id}")
    public Intervention modify(@PathVariable Long id, @RequestBody Intervention valeur) {
        return service.modifyIntervention(id, valeur);
    }

    @Operation(summary = "Supprimer une intervention")
    @ApiResponse(responseCode = "204", description = "Intervention supprimee", content = @Content)
    @ApiResponse(responseCode = "404", description = "Intervention introuvable",
            content = @Content(mediaType = "application/json", schema = @Schema(type = "object")))
    @ApiResponse(responseCode = "409", description = "Intervention liee a une inspection ou un rapport",
            content = @Content(mediaType = "application/json", schema = @Schema(type = "object")))
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        service.removeIntervention(id);
    }

    @Operation(summary = "Consulter les interventions d'un technicien")
    @GetMapping("/technicien/{technicienId}")
    public List<Intervention> parTechnicien(@PathVariable Long technicienId) {
        return service.retrieveByTechnicien(technicienId);
    }

    @Operation(summary = "Consulter les interventions d'un signalement")
    @GetMapping("/signalement/{signalementId}")
    public List<Intervention> parSignalement(@PathVariable Long signalementId) {
        return service.retrieveBySignalement(signalementId);
    }

    @Operation(summary = "Modifier le statut d'une intervention")
    @PatchMapping("/{id}/status")
    public Intervention changerStatut(@PathVariable Long id, @RequestParam StatutIntervention statut) {
        return service.changerStatut(id, statut);
    }

}
