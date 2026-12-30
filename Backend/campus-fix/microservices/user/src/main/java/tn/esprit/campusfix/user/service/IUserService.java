package tn.esprit.campusfix.user.service;

import java.util.List;
import tn.esprit.campusfix.user.dto.TechnicienSummaryResponse;
import tn.esprit.campusfix.user.entities.Utilisateur;

public interface IUserService {

    List<Utilisateur> retrieveAllUsers();

    List<TechnicienSummaryResponse> retrieveActiveTechnicians();

    Utilisateur retrieveUser(Long id);

    Utilisateur retrieveByKeycloakId(String keycloakId);

    Utilisateur addUser(Utilisateur utilisateur);

    Utilisateur modifyUser(Long id, Utilisateur utilisateur);

    void removeUser(Long id);
}
