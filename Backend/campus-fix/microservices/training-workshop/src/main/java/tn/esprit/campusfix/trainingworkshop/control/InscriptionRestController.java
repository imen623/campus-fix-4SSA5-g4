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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionRequest;
import tn.esprit.campusfix.trainingworkshop.dto.InscriptionResponse;
import tn.esprit.campusfix.trainingworkshop.service.IInscriptionService;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Inscriptions", description = "Gestion des inscriptions et liste d'attente")
public class InscriptionRestController {

    private final IInscriptionService inscriptionService;

    @PostMapping("/inscriptions")
    @Operation(summary = "Inscrire un utilisateur a une session")
    @ApiResponse(responseCode = "201", description = "Inscription creee (CONFIRMEE ou LISTE_ATTENTE)")
    @ApiResponse(responseCode = "400", description = "Session annulee/terminee ou donnees invalides")
    @ApiResponse(responseCode = "404", description = "Session introuvable")
    @ApiResponse(responseCode = "409", description = "Utilisateur deja inscrit a cette session")
    public ResponseEntity<InscriptionResponse> createInscription(@Valid @RequestBody InscriptionRequest request) {
        InscriptionResponse created = inscriptionService.createInscription(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/inscriptions/{id}")
    @Operation(summary = "Consulter une inscription par id")
    @ApiResponse(responseCode = "200", description = "Inscription trouvee")
    @ApiResponse(responseCode = "404", description = "Inscription introuvable")
    public InscriptionResponse getInscriptionById(@PathVariable Long id) {
        return inscriptionService.getInscriptionById(id);
    }

    @DeleteMapping("/inscriptions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler une inscription (promeut la liste d'attente si applicable)")
    @ApiResponse(responseCode = "204", description = "Inscription annulee")
    @ApiResponse(responseCode = "400", description = "Inscription deja annulee")
    @ApiResponse(responseCode = "404", description = "Inscription introuvable")
    public void cancelInscription(@PathVariable Long id) {
        inscriptionService.cancelInscription(id);
    }

    @GetMapping("/sessions/{id}/inscriptions")
    @Operation(summary = "Lister les inscriptions d'une session")
    @ApiResponse(responseCode = "200", description = "Inscriptions de la session")
    @ApiResponse(responseCode = "404", description = "Session introuvable")
    public List<InscriptionResponse> getInscriptionsBySession(@PathVariable Long id) {
        return inscriptionService.getInscriptionsBySession(id);
    }

    @GetMapping("/users/{userId}/inscriptions")
    @Operation(summary = "Lister les inscriptions d'un utilisateur")
    @ApiResponse(responseCode = "200", description = "Inscriptions de l'utilisateur")
    public List<InscriptionResponse> getInscriptionsByUser(@PathVariable Long userId) {
        return inscriptionService.getInscriptionsByUser(userId);
    }
}
