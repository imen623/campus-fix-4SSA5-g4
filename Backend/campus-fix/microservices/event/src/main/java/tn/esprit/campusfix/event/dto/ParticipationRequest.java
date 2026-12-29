package tn.esprit.campusfix.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

/**
 * DTO de requête pour l'inscription d'un utilisateur à un événement.
 */
public class ParticipationRequest {

    @NotNull(message = "L'identifiant de l'utilisateur est obligatoire")
    @Schema(description = "Identifiant de l'utilisateur à inscrire", example = "2")
    private Long utilisateurId;

    public ParticipationRequest() {
    }

    public ParticipationRequest(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }
}
