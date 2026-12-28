package tn.esprit.campusfix.roomresource.service;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.esprit.campusfix.roomresource.entity.Reservation;

import java.util.Set;

/** Controle de propriete : seul le createur ou un gestionnaire modifie ou annule une reservation. */
final class ReservationAccess {

    private static final Set<String> MANAGERS =
            Set.of("ROLE_ADMIN", "ROLE_RESPONSABLE_MAINTENANCE", "ROLE_RESPONSABLE_EVENEMENT");

    private ReservationAccess() {
    }

    /** Sujet du jeton courant, ou null sans jeton (securite desactivee en developpement). */
    static String currentSubject() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication instanceof JwtAuthenticationToken jwt ? jwt.getToken().getSubject() : null;
    }

    static void checkOwnerOrManager(Reservation reservation) {
        if (!(SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt)) {
            return;
        }
        boolean manager = jwt.getAuthorities().stream().anyMatch(a -> MANAGERS.contains(a.getAuthority()));
        if (!manager && !jwt.getToken().getSubject().equals(reservation.getCreatedBy())) {
            throw new AccessDeniedException("Vous ne pouvez modifier que vos propres reservations");
        }
    }
}
