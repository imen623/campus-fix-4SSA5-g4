package tn.esprit.campusfix.user.control;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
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
import tn.esprit.campusfix.user.dto.TechnicienSummaryResponse;
import tn.esprit.campusfix.user.entities.Utilisateur;
import tn.esprit.campusfix.user.service.IUserService;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
@Tag(name = "Utilisateurs", description = "CRUD des utilisateurs de Campus Fix")
public class UserRestController {

    private final IUserService userService;

    @GetMapping
    @Operation(summary = "Lister les utilisateurs")
    public List<Utilisateur> retrieveAllUsers() {
        return userService.retrieveAllUsers();
    }

    @GetMapping("/techniciens")
    @PreAuthorize("hasAnyRole('ADMIN','RESPONSABLE_MAINTENANCE','TECHNICIEN')")
    @Operation(summary = "Lister les techniciens actifs pour une affectation")
    public List<TechnicienSummaryResponse> retrieveActiveTechnicians() {
        return userService.retrieveActiveTechnicians();
    }

    @GetMapping("/me")
    @Operation(summary = "Consulter le compte User lie au compte Keycloak connecte")
    public Utilisateur retrieveCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return userService.retrieveByKeycloakId(jwt.getSubject());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TECHNICIEN','RESPONSABLE_MAINTENANCE') or @userAccess.isOwner(#id, authentication)")
    @Operation(summary = "Consulter un utilisateur")
    @ApiResponse(responseCode = "200", description = "Utilisateur trouvé")
    @ApiResponse(responseCode = "404", description = "Utilisateur introuvable")
    public Utilisateur retrieveUser(@PathVariable Long id) {
        return userService.retrieveUser(id);
    }

    @PostMapping
    @Operation(summary = "Ajouter un utilisateur",
            description = "Le profil est facultatif. Les identifiants sont generes automatiquement. "
                    + "numeroEtudiant et niveau sont reserves au role ETUDIANT, sinon la requete retourne 400.")
    @ApiResponse(responseCode = "201", description = "Utilisateur crée")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @ApiResponse(responseCode = "409", description = "Email, username ou keycloakId deja utilise")
    public ResponseEntity<Utilisateur> addUser(@Valid @RequestBody Utilisateur utilisateur) {
        Utilisateur createdUser = userService.addUser(utilisateur);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(createdUser.getId())
                .toUri();
        return ResponseEntity.created(location).body(createdUser);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un utilisateur",
            description = "Remplace les informations de l'utilisateur. Un profil absent ou null retire le profil existant. "
                    + "Pour quitter le role ETUDIANT, retirer numeroEtudiant et niveau du profil, sinon erreur 400.")
    @ApiResponse(responseCode = "200", description = "Utilisateur modifie")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @ApiResponse(responseCode = "404", description = "Utilisateur introuvable")
    @ApiResponse(responseCode = "409", description = "Email, username ou keycloakId deja utilise")
    public Utilisateur modifyUser(@PathVariable Long id, @Valid @RequestBody Utilisateur utilisateur) {
        return userService.modifyUser(id, utilisateur);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer un utilisateur")
    @ApiResponse(responseCode = "204", description = "Utilisateur supprimé")
    @ApiResponse(responseCode = "404", description = "Utilisateur introuvable")
    public void removeUser(@PathVariable Long id) {
        userService.removeUser(id);
    }
}
