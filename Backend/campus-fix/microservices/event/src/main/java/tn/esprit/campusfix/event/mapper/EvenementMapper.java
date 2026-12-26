package tn.esprit.campusfix.event.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.campusfix.event.dto.EvenementRequest;
import tn.esprit.campusfix.event.dto.EvenementResponse;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.entity.StatutEvenement;

/**
 * Mapper manuel pour convertir entre les entités Evenement et leurs DTOs.
 */
@Component
public class EvenementMapper {

    /**
     * Convertit une requête de création en entité Evenement avec le statut initial BROUILLON.
     *
     * @param request DTO de requête
     * @return Entité Evenement initialisée
     */
    public Evenement toEntity(EvenementRequest request) {
        if (request == null) {
            return null;
        }
        Evenement evenement = new Evenement();
        evenement.setTitre(request.getTitre());
        evenement.setDescription(request.getDescription());
        evenement.setDateDebut(request.getDateDebut());
        evenement.setDateFin(request.getDateFin());
        evenement.setClubId(request.getClubId());
        evenement.setSalleId(request.getSalleId());
        evenement.setOrganisateurId(request.getOrganisateurId());
        evenement.setCapaciteMax(request.getCapaciteMax());
        evenement.setStatut(StatutEvenement.BROUILLON);
        return evenement;
    }

    /**
     * Met à jour une entité existante à partir du DTO de requête.
     *
     * @param evenement Entité à mettre à jour
     * @param request DTO contenant les nouvelles valeurs
     */
    public void updateEntityFromRequest(Evenement evenement, EvenementRequest request) {
        if (evenement == null || request == null) {
            return;
        }
        evenement.setTitre(request.getTitre());
        evenement.setDescription(request.getDescription());
        evenement.setDateDebut(request.getDateDebut());
        evenement.setDateFin(request.getDateFin());
        evenement.setClubId(request.getClubId());
        evenement.setSalleId(request.getSalleId());
        evenement.setOrganisateurId(request.getOrganisateurId());
        evenement.setCapaciteMax(request.getCapaciteMax());
    }

    /**
     * Convertit une entité Evenement en DTO de réponse.
     *
     * @param evenement Entité Evenement
     * @return DTO EvenementResponse
     */
    public EvenementResponse toResponse(Evenement evenement) {
        if (evenement == null) {
            return null;
        }
        return new EvenementResponse(
                evenement.getId(),
                evenement.getTitre(),
                evenement.getDescription(),
                evenement.getDateDebut(),
                evenement.getDateFin(),
                evenement.getClubId(),
                evenement.getSalleId(),
                evenement.getOrganisateurId(),
                evenement.getCapaciteMax(),
                evenement.getStatut()
        );
    }
}
