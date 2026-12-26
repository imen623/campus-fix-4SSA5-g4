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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.campusfix.trainingworkshop.dto.SessionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.SessionResponse;
import tn.esprit.campusfix.trainingworkshop.dto.SessionStatsResponse;
import tn.esprit.campusfix.trainingworkshop.dto.SessionStatutRequest;
import tn.esprit.campusfix.trainingworkshop.service.ISessionService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Sessions", description = "Gestion des sessions de formation et statistiques")
public class SessionRestController {

    private final ISessionService sessionService;

    @PostMapping("/sessions")
    @Operation(summary = "Creer une session de formation")
    @ApiResponse(responseCode = "201", description = "Session creee")
    @ApiResponse(responseCode = "400", description = "Dates ou capacite invalides")
    @ApiResponse(responseCode = "404", description = "Formation introuvable")
    public ResponseEntity<SessionResponse> createSession(@Valid @RequestBody SessionRequest request) {
        SessionResponse created = sessionService.createSession(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/sessions")
    @Operation(summary = "Lister toutes les sessions")
    @ApiResponse(responseCode = "200", description = "Liste des sessions")
    public List<SessionResponse> getAllSessions() {
        return sessionService.getAllSessions();
    }

    @GetMapping("/sessions/{id}")
    @Operation(summary = "Consulter une session par id")
    @ApiResponse(responseCode = "200", description = "Session trouvee")
    @ApiResponse(responseCode = "404", description = "Session introuvable")
    public SessionResponse getSessionById(@PathVariable Long id) {
        return sessionService.getSessionById(id);
    }

    @PutMapping("/sessions/{id}")
    @Operation(summary = "Modifier une session")
    @ApiResponse(responseCode = "200", description = "Session modifiee")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "404", description = "Session ou formation introuvable")
    public SessionResponse updateSession(
            @PathVariable Long id,
            @Valid @RequestBody SessionRequest request) {
        return sessionService.updateSession(id, request);
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une session")
    @ApiResponse(responseCode = "204", description = "Session supprimee")
    @ApiResponse(responseCode = "404", description = "Session introuvable")
    public void deleteSession(@PathVariable Long id) {
        sessionService.deleteSession(id);
    }

    @GetMapping("/formations/{id}/sessions")
    @Operation(summary = "Lister les sessions d'une formation")
    @ApiResponse(responseCode = "200", description = "Sessions de la formation")
    @ApiResponse(responseCode = "404", description = "Formation introuvable")
    public List<SessionResponse> getSessionsByFormation(@PathVariable Long id) {
        return sessionService.getSessionsByFormation(id);
    }

    @PatchMapping("/sessions/{id}/statut")
    @Operation(summary = "Modifier le statut d'une session")
    @ApiResponse(responseCode = "200", description = "Statut modifie")
    @ApiResponse(responseCode = "400", description = "Statut invalide")
    @ApiResponse(responseCode = "404", description = "Session introuvable")
    public SessionResponse updateStatut(
            @PathVariable Long id,
            @Valid @RequestBody SessionStatutRequest request) {
        return sessionService.updateStatut(id, request);
    }

    @GetMapping("/sessions/{id}/stats")
    @Operation(summary = "Statistiques d'une session (taux de remplissage et taux de presence)")
    @ApiResponse(responseCode = "200", description = "Statistiques calculees")
    @ApiResponse(responseCode = "404", description = "Session introuvable")
    public SessionStatsResponse getSessionStats(@PathVariable Long id) {
        return sessionService.getSessionStats(id);
    }
}
