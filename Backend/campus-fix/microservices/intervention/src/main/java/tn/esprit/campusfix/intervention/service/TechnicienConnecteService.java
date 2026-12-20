package tn.esprit.campusfix.intervention.service;

import feign.FeignException;
import feign.RetryableException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.campusfix.intervention.client.UserClient;
import tn.esprit.campusfix.intervention.dto.TechnicienIdentityResponse;

@Service
@RequiredArgsConstructor
public class TechnicienConnecteService {
    private final UserClient userClient;

    public Long verifierIdentite(Long technicienId, Jwt jwt) {
        if (technicienId == null || technicienId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "technicienAffecteId obligatoire et positif");
        }
        if (jwt == null || jwt.getSubject() == null || jwt.getSubject().isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Identite Keycloak du technicien absente");
        }
        TechnicienIdentityResponse utilisateur;
        try {
            utilisateur = userClient.retrieveIdentity(technicienId, "Bearer " + jwt.getTokenValue());
        } catch (FeignException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Compte technicien non lie au compte connecte");
        } catch (FeignException.ServiceUnavailable | RetryableException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Le service User est indisponible");
        } catch (FeignException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Impossible de verifier le compte technicien");
        }
        if (utilisateur == null || !technicienId.equals(utilisateur.id())
                || !jwt.getSubject().equals(utilisateur.keycloakId())
                || !"TECHNICIEN".equals(utilisateur.role()) || !"ACTIF".equals(utilisateur.statut())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "L'affectation doit correspondre au compte technicien actif connecte");
        }
        return utilisateur.id();
    }
}
