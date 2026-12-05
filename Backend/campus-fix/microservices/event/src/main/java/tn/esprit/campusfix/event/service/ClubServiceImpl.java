package tn.esprit.campusfix.event.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.campusfix.event.dto.ClubRequest;
import tn.esprit.campusfix.event.dto.ClubResponse;
import tn.esprit.campusfix.event.entity.Club;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.exception.ResourceNotFoundException;
import tn.esprit.campusfix.event.repository.ClubRepository;
import tn.esprit.campusfix.event.repository.EvenementRepository;

@Service
@Transactional
public class ClubServiceImpl implements ClubService {
    private final ClubRepository clubRepository;
    private final EvenementRepository evenementRepository;

    public ClubServiceImpl(ClubRepository clubRepository, EvenementRepository evenementRepository) {
        this.clubRepository = clubRepository;
        this.evenementRepository = evenementRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClubResponse> listerClubs() {
        return clubRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ClubResponse recupererClub(Long id) {
        return toResponse(trouverClub(id));
    }

    @Override
    public ClubResponse creerClub(ClubRequest request) {
        Club club = new Club(request.nom(), request.description());
        return toResponse(clubRepository.save(club));
    }

    @Override
    public ClubResponse modifierClub(Long id, ClubRequest request) {
        Club club = trouverClub(id);
        club.setNom(request.nom());
        club.setDescription(request.description());
        return toResponse(clubRepository.save(club));
    }

    @Override
    public void supprimerClub(Long id) {
        Club club = trouverClub(id);
        if (evenementRepository.existsByClubId(id)) {
            throw new ConflictException("Impossible de supprimer un club lie a des evenements.");
        }
        clubRepository.delete(club);
    }

    private Club trouverClub(Long id) {
        return clubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Club introuvable avec l'identifiant " + id));
    }

    private ClubResponse toResponse(Club club) {
        return new ClubResponse(club.getId(), club.getNom(), club.getDescription());
    }
}
