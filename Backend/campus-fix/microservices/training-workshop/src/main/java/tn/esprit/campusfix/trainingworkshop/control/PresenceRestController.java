package tn.esprit.campusfix.trainingworkshop.control;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceRequest;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceResponse;
import tn.esprit.campusfix.trainingworkshop.dto.PresenceUpdateRequest;
import tn.esprit.campusfix.trainingworkshop.service.IPresenceService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Presences", description = "Suivi des presences aux seances")
public class PresenceRestController {

    private final IPresenceService presenceService;

    @PostMapping("/presences")
    @Operation(summary = "Enregistrer une presence pour une inscription CONFIRMEE")
    @ApiResponse(responseCode = "201", description = "Presence enregistree")
    @ApiResponse(responseCode = "400", description = "Inscription non confirmee ou date hors session")
    @ApiResponse(responseCode = "404", description = "Inscription introuvable")
    @ApiResponse(responseCode = "409", description = "Presence deja enregistree pour cette date")
    public ResponseEntity<PresenceResponse> createPresence(@Valid @RequestBody PresenceRequest request) {
        PresenceResponse created = presenceService.createPresence(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/presences/{id}")
    @Operation(summary = "Consulter une presence par id")
    @ApiResponse(responseCode = "200", description = "Presence trouvee")
    @ApiResponse(responseCode = "404", description = "Presence introuvable")
    public PresenceResponse getPresenceById(@PathVariable Long id) {
        return presenceService.getPresenceById(id);
    }

    @PutMapping("/presences/{id}")
    @Operation(summary = "Mettre a jour une presence")
    @ApiResponse(responseCode = "200", description = "Presence mise a jour")
    @ApiResponse(responseCode = "400", description = "Donnees invalides ou date hors session")
    @ApiResponse(responseCode = "404", description = "Presence introuvable")
    @ApiResponse(responseCode = "409", description = "Conflit avec une presence existante")
    public PresenceResponse updatePresence(
            @PathVariable Long id,
            @Valid @RequestBody PresenceUpdateRequest request) {
        return presenceService.updatePresence(id, request);
    }

    @DeleteMapping("/presences/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une presence")
    @ApiResponse(responseCode = "204", description = "Presence supprimee")
    @ApiResponse(responseCode = "404", description = "Presence introuvable")
    public void deletePresence(@PathVariable Long id) {
        presenceService.deletePresence(id);
    }

    @GetMapping("/sessions/{id}/presences")
    @Operation(summary = "Lister les presences d'une session")
    @ApiResponse(responseCode = "200", description = "Presences de la session")
    @ApiResponse(responseCode = "404", description = "Session introuvable")
    public List<PresenceResponse> getPresencesBySession(@PathVariable Long id) {
        return presenceService.getPresencesBySession(id);
    }

    @GetMapping("/inscriptions/{id}/presences")
    @Operation(summary = "Lister les presences d'une inscription")
    @ApiResponse(responseCode = "200", description = "Presences de l'inscription")
    @ApiResponse(responseCode = "404", description = "Inscription introuvable")
    public List<PresenceResponse> getPresencesByInscription(@PathVariable Long id) {
        return presenceService.getPresencesByInscription(id);
    }
}
