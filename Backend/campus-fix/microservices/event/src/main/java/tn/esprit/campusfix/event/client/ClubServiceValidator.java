package tn.esprit.campusfix.event.client;

import feign.FeignException;
import feign.RetryableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.event.client.dto.ClubDTO;
import tn.esprit.campusfix.event.exception.BadRequestException;
import tn.esprit.campusfix.event.exception.ServiceUnavailableException;

/**
 * Service intermédiaire assurant la validation des clubs via le client Feign
 * avec gestion des erreurs 400 et 503.
 */
@Service
public class ClubServiceValidator {

    private static final Logger log = LoggerFactory.getLogger(ClubServiceValidator.class);

    private final ClubClient clubClient;
    private final boolean clubValidationEnabled;

    public ClubServiceValidator(
            ClubClient clubClient,
            @Value("${club.validation.enabled:true}") boolean clubValidationEnabled) {
        this.clubClient = clubClient;
        this.clubValidationEnabled = clubValidationEnabled;
    }

    /**
     * Vérifie qu'un club existe par son identifiant.
     * Si la validation distante est désactivée (ex: profil dev sans Club Service),
     * ignore l'appel Feign tout en journalisant un avertissement.
     * En cas d'absence (404), lève une BadRequestException (400).
     * En cas d'indisponibilité du service, lève une ServiceUnavailableException (503).
     *
     * @param clubId Identifiant du club à valider
     * @return DTO du club trouvé
     */
    public ClubDTO validerClubExiste(Long clubId) {
        if (clubId == null) {
            throw new BadRequestException("L'identifiant du club ne peut pas être nul.");
        }
        if (!clubValidationEnabled) {
            log.warn("Validation distante du club désactivée (club.validation.enabled=false) : clubId={} accepté sans appel au Club Service.", clubId);
            return new ClubDTO(clubId, "Club (mode dev)", null);
        }
        try {
            ClubDTO club = clubClient.getClubById(clubId);
            if (club == null) {
                throw new BadRequestException("Le club spécifié avec l'identifiant " + clubId + " n'existe pas.");
            }
            return club;
        } catch (FeignException.NotFound ex) {
            log.warn("Club non trouvé pour l'identifiant {} : {}", clubId, ex.getMessage());
            throw new BadRequestException("Le club spécifié avec l'identifiant " + clubId + " n'existe pas.");
        } catch (RetryableException ex) {
            log.error("Impossible de joindre le Club Service pour l'identifiant {} : {}", clubId, ex.getMessage());
            throw new ServiceUnavailableException("Le service Club est actuellement indisponible. Veuillez réessayer plus tard.");
        } catch (FeignException ex) {
            log.error("Erreur Feign lors de la communication avec le Club Service ({}) : {}", ex.status(), ex.getMessage());
            if (ex.status() == 404) {
                throw new BadRequestException("Le club spécifié avec l'identifiant " + clubId + " n'existe pas.");
            }
            throw new ServiceUnavailableException("Le service Club est actuellement indisponible (code " + ex.status() + ").");
        } catch (Exception ex) {
            log.error("Erreur inattendue lors de la vérification du club {} : {}", clubId, ex.getMessage());
            throw new ServiceUnavailableException("Le service Club est actuellement indisponible.");
        }
    }
}
