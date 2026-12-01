package tn.esprit.campusfix.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.campusfix.user.entities.Utilisateur;

public interface UserRepository extends JpaRepository<Utilisateur, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByKeycloakIdAndIdNot(String keycloakId, Long id);
}
