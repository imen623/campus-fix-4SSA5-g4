package tn.esprit.campusfix.event.client;

import org.springframework.stereotype.Service;
import tn.esprit.campusfix.event.client.dto.ClubDTO;
import tn.esprit.campusfix.event.exception.BadRequestException;
import tn.esprit.campusfix.event.entity.Club;
import tn.esprit.campusfix.event.repository.ClubRepository;

/**
 * Valide le club dans la base locale du microservice Event.
 */
@Service
public class ClubServiceValidator {

    private final ClubRepository clubRepository;

    public ClubServiceValidator(ClubRepository clubRepository) {
        this.clubRepository = clubRepository;
    }

    /**
     * Vérifie qu'un club existe par son identifiant.
     * Un club absent empêche la création ou la modification de l'événement (400).
     *
     * @param clubId Identifiant du club à valider
     * @return DTO du club trouvé
     */
    public ClubDTO validerClubExiste(Long clubId) {
        if (clubId == null) {
            throw new BadRequestException("L'identifiant du club ne peut pas être nul.");
        }
        Club club = clubRepository.findById(clubId)
                .orElseThrow(() -> new BadRequestException(
                        "Le club spécifié avec l'identifiant " + clubId + " n'existe pas."));
        return new ClubDTO(club.getId(), club.getNom(), club.getDescription());
    }
}
