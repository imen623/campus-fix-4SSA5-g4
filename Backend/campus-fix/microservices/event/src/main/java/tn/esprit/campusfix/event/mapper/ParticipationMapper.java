package tn.esprit.campusfix.event.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.campusfix.event.dto.ParticipationRequest;
import tn.esprit.campusfix.event.dto.ParticipationResponse;
import tn.esprit.campusfix.event.entity.Participation;
import tn.esprit.campusfix.event.entity.StatutParticipation;

import java.time.LocalDateTime;

/**
 * Mapper manuel pour convertir entre les entités Participation et leurs DTOs.
 */
@Component
public class ParticipationMapper {

    /**
     * Convertit une requête d'inscription en entité Participation avec statut initial INSCRIT.
     *
     * @param request DTO de requête
     * @param evenementId Identifiant de l'événement
     * @return Entité Participation initialisée
     */
    public Participation toEntity(ParticipationRequest request, Long evenementId) {
        if (request == null) {
            return null;
        }
        Participation participation = new Participation();
        participation.setEvenementId(evenementId);
        participation.setUtilisateurId(request.getUtilisateurId());
        participation.setDateParticipation(LocalDateTime.now());
        participation.setStatut(StatutParticipation.INSCRIT);
        return participation;
    }

    /**
     * Convertit une entité Participation en DTO de réponse.
     *
     * @param participation Entité Participation
     * @return DTO ParticipationResponse
     */
    public ParticipationResponse toResponse(Participation participation) {
        if (participation == null) {
            return null;
        }
        return new ParticipationResponse(
                participation.getId(),
                participation.getEvenementId(),
                participation.getUtilisateurId(),
                participation.getDateParticipation(),
                participation.getStatut()
        );
    }
}
