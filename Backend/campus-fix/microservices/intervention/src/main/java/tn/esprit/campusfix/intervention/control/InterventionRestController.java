package tn.esprit.campusfix.intervention.control;

import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.dto.request.InterventionRequest;
import tn.esprit.campusfix.intervention.mapper.RequestEntityMapper;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.service.InterventionService;
import tn.esprit.campusfix.intervention.dto.TechnicienResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Objects;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import tn.esprit.campusfix.intervention.service.TechnicienConnecteService;
import tn.esprit.campusfix.intervention.service.RappelsInterventionService;
import tn.esprit.campusfix.intervention.dto.RappelsTechnicienResponse;

@RestController
@RequestMapping("/api/interventions")
@AllArgsConstructor
@Tag(name = "Gestion Intervention", description = "Planification, suivi et affectation des interventions")
public class InterventionRestController {
    private final InterventionService service;
    private final TechnicienConnecteService technicienConnecteService;
    private final RappelsInterventionService rappelsInterventionService;
    private final RequestEntityMapper requestEntityMapper;

    @Operation(summary = "Consulter les rappels du technicien connecte",
            description = "Interventions planifiees en retard ou a venir aujourd'hui, fuseau Africa/Tunis. "
                    + "Le technicien est identifie par son jeton Keycloak et son compte User lie.")
    @ApiResponse(responseCode = "200", description = "Rappels du technicien, listes vides si aucun rappel")
    @ApiResponse(responseCode = "401", description = "Jeton absent ou invalide")
    @ApiResponse(responseCode = "403", description = "Compte technicien non autorise, inactif ou non lie")
    @ApiResponse(responseCode = "503", description = "Service User indisponible")
    @GetMapping("/mes-rappels")
    public RappelsTechnicienResponse mesRappels(@AuthenticationPrincipal Jwt jwt) {
        return rappelsInterventionService.consulterMesRappels(jwt);
    }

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
    public Intervention add(@Valid @RequestBody InterventionRequest requete, @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {
        Intervention valeur = requestEntityMapper.toEntity(requete);
        if (!estResponsable(authentication)) {
            valeur.setTechnicienAffecteId(technicienConnecteService.verifierIdentite(valeur.getTechnicienAffecteId(), jwt));
        }
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Identite du createur absente du jeton");
        }
        valeur.setCreateurKeycloakId(jwt.getSubject());
        return service.addIntervention(valeur);
    }

    @Operation(summary = "Modifier une intervention",
            description = "Un responsable peut modifier toute intervention ; un technicien peut modifier celle qu'il a creee.")
    @PutMapping("/{id}")
    public Intervention modify(@PathVariable Long id, @Valid @RequestBody InterventionRequest valeur,
            @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        Intervention existant = verifierModification(id, jwt, authentication, false);
        Intervention demande = requestEntityMapper.toEntity(valeur);
        if (!estResponsable(authentication)
                && !Objects.equals(existant.getTechnicienAffecteId(), demande.getTechnicienAffecteId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "La modification de l'affectation est reservee aux responsables");
        }
        return service.modifyIntervention(id, demande);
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
    public Intervention changerStatut(@PathVariable Long id, @RequestParam StatutIntervention statut,
            @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
        verifierModification(id, jwt, authentication, true);
        return service.changerStatut(id, statut);
    }

    @Operation(summary = "Prendre en charge une intervention avec le compte technicien connecte",
            description = "technicienId est l'identifiant User dont keycloakId correspond au sub du jeton. "
                    + "L'intervention passe a EN_COURS. Une affectation a un autre technicien est refusee.")
    @PatchMapping("/{id}/prise-en-charge")
    public Intervention prendreEnCharge(@PathVariable Long id, @RequestParam Long technicienId,
            @AuthenticationPrincipal Jwt jwt) {
        Long identite = technicienConnecteService.verifierIdentite(technicienId, jwt);
        return service.prendreEnCharge(id, identite);
    }

    private Intervention verifierModification(Long id, Jwt jwt, Authentication authentication,
            boolean autoriserTechnicienAssigne) {
        Intervention intervention = service.retrieveIntervention(id);
        if (estResponsable(authentication)) {
            return intervention;
        }
        Long technicienId = technicienConnecteService.recupererTechnicienConnecte(jwt);
        boolean auteur = jwt.getSubject().equals(intervention.getCreateurKeycloakId());
        boolean assigne = technicienId.equals(intervention.getTechnicienAffecteId());
        if (!auteur && !(autoriserTechnicienAssigne && assigne)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Seul le technicien createur peut modifier cette intervention");
        }
        return intervention;
    }

    private boolean estResponsable(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(authority ->
                "ROLE_ADMIN".equals(authority.getAuthority())
                        || "ROLE_RESPONSABLE_MAINTENANCE".equals(authority.getAuthority()));
    }

}
