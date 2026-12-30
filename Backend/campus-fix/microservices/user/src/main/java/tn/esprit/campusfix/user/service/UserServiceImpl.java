package tn.esprit.campusfix.user.service;

import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.campusfix.user.dto.TechnicienSummaryResponse;
import tn.esprit.campusfix.user.entities.Profil;
import tn.esprit.campusfix.user.entities.Role;
import tn.esprit.campusfix.user.entities.StatutUtilisateur;
import tn.esprit.campusfix.user.entities.Utilisateur;
import tn.esprit.campusfix.user.exception.UserAlreadyExistsException;
import tn.esprit.campusfix.user.exception.UserNotFoundException;
import tn.esprit.campusfix.user.repository.UserRepository;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements IUserService {

    private final UserRepository userRepository;
    private final ProfilService profilService;

    @Override
    public List<Utilisateur> retrieveAllUsers() {
        log.debug("Consultation de la liste des utilisateurs");
        return userRepository.findAll();
    }

    @Override
    public List<TechnicienSummaryResponse> retrieveActiveTechnicians() {
        return userRepository.findByRoleAndStatutOrderByPrenomAscNomAsc(Role.TECHNICIEN, StatutUtilisateur.ACTIF)
                .stream().map(user -> new TechnicienSummaryResponse(
                        user.getId(), user.getPrenom(), user.getNom(), user.getEmail()))
                .toList();
    }

    @Override
    public Utilisateur retrieveUser(Long id) {
        log.debug("Consultation de l'utilisateur id={}", id);
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    @Override
    public Utilisateur retrieveByKeycloakId(String keycloakId) {
        if (keycloakId == null || keycloakId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Identifiant Keycloak absent du jeton");
        }
        return userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Aucun compte User lie au compte Keycloak connecte"));
    }

    @Override
    @Transactional
    public Utilisateur addUser(Utilisateur utilisateur) {
        log.debug("Creation d'un utilisateur");
        // Les identifiants de l'utilisateur et du profil sont generes par la base.
        Utilisateur newUser = new Utilisateur();
        copyUserDetails(utilisateur, newUser);
        newUser.setProfil(profilService.updateProfil(newUser.getRole(), utilisateur.getProfil(), null));
        verifyUniqueFields(newUser, null);
        return userRepository.save(newUser);
    }

    @Override
    @Transactional
    public Utilisateur modifyUser(Long id, Utilisateur utilisateur) {
        log.debug("Modification de l'utilisateur id={}", id);
        Utilisateur existingUser = retrieveUser(id);
        Utilisateur normalizedUser = new Utilisateur();
        copyUserDetails(utilisateur, normalizedUser);
        verifyUniqueFields(normalizedUser, id);

        Profil profil = profilService.updateProfil(
                normalizedUser.getRole(), utilisateur.getProfil(), existingUser.getProfil());
        copyUserDetails(normalizedUser, existingUser);
        existingUser.setProfil(profil);
        return userRepository.save(existingUser);
    }

    @Override
    @Transactional
    public void removeUser(Long id) {
        log.debug("Suppression de l'utilisateur id={}", id);
        userRepository.delete(retrieveUser(id));
    }

    private void verifyUniqueFields(Utilisateur utilisateur, Long excludedId) {
        boolean emailUsed = excludedId == null
                ? userRepository.existsByEmailIgnoreCase(utilisateur.getEmail())
                : userRepository.existsByEmailIgnoreCaseAndIdNot(utilisateur.getEmail(), excludedId);
        if (emailUsed) {
            throw new UserAlreadyExistsException("email");
        }

        boolean usernameUsed = excludedId == null
                ? userRepository.existsByUsernameIgnoreCase(utilisateur.getUsername())
                : userRepository.existsByUsernameIgnoreCaseAndIdNot(utilisateur.getUsername(), excludedId);
        if (usernameUsed) {
            throw new UserAlreadyExistsException("username");
        }

        if (utilisateur.getKeycloakId() != null) {
            boolean keycloakIdUsed = excludedId == null
                    ? userRepository.existsByKeycloakId(utilisateur.getKeycloakId())
                    : userRepository.existsByKeycloakIdAndIdNot(utilisateur.getKeycloakId(), excludedId);
            if (keycloakIdUsed) {
                throw new UserAlreadyExistsException("keycloakId");
            }
        }
    }

    private void copyUserDetails(Utilisateur source, Utilisateur target) {
        target.setKeycloakId(trimToNull(source.getKeycloakId()));
        target.setUsername(source.getUsername().trim());
        target.setEmail(source.getEmail().trim().toLowerCase(Locale.ROOT));
        target.setPrenom(source.getPrenom().trim());
        target.setNom(source.getNom().trim());
        target.setRole(source.getRole());
        target.setStatut(source.getStatut());
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
