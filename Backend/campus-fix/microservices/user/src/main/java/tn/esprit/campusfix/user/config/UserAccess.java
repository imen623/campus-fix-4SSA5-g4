package tn.esprit.campusfix.user.config;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.user.repository.UserRepository;

@Component("userAccess")
@RequiredArgsConstructor
public class UserAccess {
    private final UserRepository userRepository;

    public boolean isOwner(Long id, Authentication authentication) {
        if (id == null || authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)
                || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            return false;
        }
        return userRepository.existsByIdAndKeycloakId(id, jwt.getSubject());
    }
}
