package tn.esprit.campusfix.event.service;

import java.util.List;
import tn.esprit.campusfix.event.dto.ClubRequest;
import tn.esprit.campusfix.event.dto.ClubResponse;

public interface ClubService {
    List<ClubResponse> listerClubs();
    ClubResponse recupererClub(Long id);
    ClubResponse creerClub(ClubRequest request);
    ClubResponse modifierClub(Long id, ClubRequest request);
    void supprimerClub(Long id);
}
