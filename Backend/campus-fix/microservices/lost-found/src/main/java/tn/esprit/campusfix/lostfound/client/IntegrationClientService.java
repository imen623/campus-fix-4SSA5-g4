package tn.esprit.campusfix.lostfound.client;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import tn.esprit.campusfix.lostfound.client.dto.EventDTO;
import tn.esprit.campusfix.lostfound.client.dto.RoomDTO;
import tn.esprit.campusfix.lostfound.client.dto.UserDTO;
import tn.esprit.campusfix.lostfound.exception.ResourceNotFoundException;
import tn.esprit.campusfix.lostfound.exception.ServiceUnavailableException;

import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Supplier;

@Service
public class IntegrationClientService {

    private static final Logger log = LoggerFactory.getLogger(IntegrationClientService.class);

    private static final String CACHE = "lostfound.integration.";

    @Value("${integration.mock-enabled:false}")
    private boolean mockEnabled;

    @Value("${integration.mock-user-id:1}")
    private Long mockUserId;

    private final UserClient userClient;
    private final RoomClient roomClient;
    private final EventClient eventClient;

    public IntegrationClientService(UserClient userClient, RoomClient roomClient, EventClient eventClient) {
        this.userClient = userClient;
        this.roomClient = roomClient;
        this.eventClient = eventClient;
    }

    /** Utilisateur connecte, resolu par le service User a partir du JWT relaye. */
    public UserDTO getCurrentUser() {
        if (mockEnabled) {
            return getUser(mockUserId);
        }
        UserDTO user;
        try {
            user = userClient.getCurrentUser();
        } catch (FeignException.NotFound e) {
            throw new AccessDeniedException("Aucun compte User n'est lié au compte Keycloak connecté.");
        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            throw new AccessDeniedException("Le service User a refusé le jeton de l'utilisateur connecté.");
        } catch (Exception e) {
            log.error("User microservice unavailable while resolving the current user: {}", e.getMessage());
            throw new ServiceUnavailableException("Le service User est indisponible.");
        }
        if (user.getStatut() != null && !"ACTIF".equals(user.getStatut())) {
            throw new AccessDeniedException("Le compte de l'utilisateur connecté n'est pas actif.");
        }
        memoriser("user." + user.getId(), Optional.of(user));
        return user;
    }

    public void verifierUtilisateur(Long userId) {
        verifier("user", "Utilisateur introuvable", userId, () -> userClient.getUserById(userId));
    }

    public void verifierSalle(Long roomId) {
        verifier("room-resource", "Salle introuvable", roomId, () -> roomClient.getRoomById(roomId));
    }

    public void verifierEvenement(Long eventId) {
        verifier("event", "Événement introuvable", eventId, () -> eventClient.getEventById(eventId));
    }

    // Avant une ecriture : la reference doit exister, une panne ne doit pas la faire passer pour valide.
    private void verifier(String service, String absent, Long id, Supplier<?> appel) {
        if (id == null || mockEnabled) {
            return;
        }
        try {
            memoriser(service + "." + id, Optional.ofNullable(appel.get()));
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException(absent + " avec l'ID: " + id);
        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            throw new AccessDeniedException("Le service " + service + " a refusé l'accès à la ressource " + id + ".");
        } catch (Exception e) {
            log.error("{} microservice unavailable while checking id {}: {}", service, id, e.getMessage());
            throw new ServiceUnavailableException("Le service " + service + " est indisponible.");
        }
    }

    /**
     * Lecture d'enrichissement (noms affiches) : jamais bloquante, null si l'information est
     * absente ou interdite a l'appelant. Le resultat est garde le temps de la requete HTTP et un
     * service en panne n'est sollicite qu'une fois, pour ne pas multiplier les appels sur une liste.
     */
    @SuppressWarnings("unchecked")
    private <T> T lire(String service, Long id, Supplier<T> appel) {
        if (dejaLu(service + ".indisponible") != null) {
            return null;
        }
        Object connu = dejaLu(service + "." + id);
        if (connu != null) {
            return ((Optional<T>) connu).orElse(null);
        }
        T resultat = null;
        try {
            resultat = appel.get();
        } catch (FeignException.NotFound | FeignException.Unauthorized | FeignException.Forbidden e) {
            log.debug("{} {} not readable by the caller: HTTP {}", service, id, e.status());
        } catch (Exception e) {
            log.warn("{} microservice unavailable, response not enriched: {}", service, e.getMessage());
            memoriser(service + ".indisponible", true);
        }
        memoriser(service + "." + id, Optional.ofNullable(resultat));
        return resultat;
    }

    private static Object dejaLu(String cle) {
        RequestAttributes requete = RequestContextHolder.getRequestAttributes();
        return requete == null ? null : requete.getAttribute(CACHE + cle, RequestAttributes.SCOPE_REQUEST);
    }

    private static void memoriser(String cle, Object valeur) {
        RequestAttributes requete = RequestContextHolder.getRequestAttributes();
        if (requete != null) {
            requete.setAttribute(CACHE + cle, valeur, RequestAttributes.SCOPE_REQUEST);
        }
    }

    public UserDTO getUser(Long userId) {
        if (userId == null) {
            return null;
        }
        if (mockEnabled) {
            log.info("[Integration MOCK] Resolving mock user for ID: {}", userId);
            return UserDTO.builder()
                    .id(userId)
                    .nom("MockNom")
                    .prenom("MockPrenom")
                    .email("user" + userId + "@campusfix.tn")
                    .role("ETUDIANT")
                    .build();
        }
        return lire("user", userId, () -> userClient.getUserById(userId));
    }

    public RoomDTO getRoom(Long roomId) {
        if (roomId == null) {
            return null;
        }
        if (mockEnabled) {
            log.info("[Integration MOCK] Resolving mock room for ID: {}", roomId);
            return RoomDTO.builder()
                    .id(roomId)
                    .nom("Salle-A" + roomId)
                    .batiment("Bloc Info")
                    .capacite(25)
                    .disponible(true)
                    .build();
        }
        return lire("room-resource", roomId, () -> roomClient.getRoomById(roomId));
    }

    public EventDTO getEvent(Long eventId) {
        if (eventId == null) {
            return null;
        }
        if (mockEnabled) {
            log.info("[Integration MOCK] Resolving mock event for ID: {}", eventId);
            return EventDTO.builder()
                    .id(eventId)
                    .titre("Campus Event " + eventId)
                    .date(LocalDate.now())
                    .lieu("Amphi B")
                    .build();
        }
        return lire("event", eventId, () -> eventClient.getEventById(eventId));
    }

    public static String formatUserFullName(UserDTO user) {
        if (user == null) {
            return null;
        }
        if (user.getPrenom() == null || user.getPrenom().isBlank()) {
            return user.getNom();
        }
        return user.getNom() + " " + user.getPrenom();
    }

    public boolean isMockEnabled() {
        return mockEnabled;
    }
}
