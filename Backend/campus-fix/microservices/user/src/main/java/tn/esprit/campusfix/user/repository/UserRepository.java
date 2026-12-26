package tn.esprit.campusfix.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import tn.esprit.campusfix.user.entities.Utilisateur;

public interface UserRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByKeycloakId(String keycloakId);

    boolean existsByIdAndKeycloakId(Long id, String keycloakId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByKeycloakIdAndIdNot(String keycloakId, Long id);
}
