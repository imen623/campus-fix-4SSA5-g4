package tn.esprit.campusfix.event.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.campusfix.event.dto.ClubRequest;
import tn.esprit.campusfix.event.dto.ClubResponse;
import tn.esprit.campusfix.event.service.ClubService;

@RestController
@RequestMapping("/api/clubs")
@Tag(name = "Clubs", description = "Gestion des clubs organisateurs des evenements")
public class ClubController {
    private final ClubService clubService;

    public ClubController(ClubService clubService) {
        this.clubService = clubService;
    }

    @GetMapping
    @Operation(summary = "Lister les clubs")
    public List<ClubResponse> listerClubs() {
        return clubService.listerClubs();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Recuperer un club par son identifiant")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Club trouve"),
            @ApiResponse(responseCode = "404", description = "Club introuvable")
    })
    public ClubResponse recupererClub(@PathVariable Long id) {
        return clubService.recupererClub(id);
    }

    @PostMapping
    @Operation(summary = "Creer un club")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Club cree"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides")
    })
    public ResponseEntity<ClubResponse> creerClub(@Valid @RequestBody ClubRequest request) {
        ClubResponse response = clubService.creerClub(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un club")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Club modifie"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "404", description = "Club introuvable")
    })
    public ClubResponse modifierClub(@PathVariable Long id, @Valid @RequestBody ClubRequest request) {
        return clubService.modifierClub(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un club")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Club supprime"),
            @ApiResponse(responseCode = "404", description = "Club introuvable"),
            @ApiResponse(responseCode = "409", description = "Club lie a des evenements")
    })
    public ResponseEntity<Void> supprimerClub(@PathVariable Long id) {
        clubService.supprimerClub(id);
        return ResponseEntity.noContent().build();
    }
}
