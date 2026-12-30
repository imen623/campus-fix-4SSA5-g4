package tn.esprit.campusfix.user.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import tn.esprit.campusfix.user.entities.Role;
import tn.esprit.campusfix.user.entities.StatutUtilisateur;
import tn.esprit.campusfix.user.entities.Utilisateur;

public interface UserRepository extends JpaRepository<Utilisateur, Long> {

    List<Utilisateur> findByRoleAndStatutOrderByPrenomAscNomAsc(Role role, StatutUtilisateur statut);

    Optional<Utilisateur> findByKeycloakId(String keycloakId);

    boolean existsByIdAndKeycloakId(Long id, String keycloakId);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByKeycloakIdAndIdNot(String keycloakId, Long id);
}
