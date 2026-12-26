package tn.esprit.campusfix.event.client;

import feign.FeignException;
import feign.RetryableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.event.client.dto.ReservationSalleRequest;
import tn.esprit.campusfix.event.client.dto.ReservationSalleResponse;
import tn.esprit.campusfix.event.entity.Evenement;
import tn.esprit.campusfix.event.exception.BadRequestException;
import tn.esprit.campusfix.event.exception.ConflictException;
import tn.esprit.campusfix.event.exception.ServiceUnavailableException;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service intermédiaire assurant la réservation des salles via le client Feign
 * vers le Room & Resource Service, avec traduction des erreurs HTTP :
 * 404 -> 400, 409 -> 409, service injoignable -> 503.
 */
@Service
public class RoomResourceServiceValidator {

    private static final Logger log = LoggerFactory.getLogger(RoomResourceServiceValidator.class);
    private static final Pattern MESSAGE_PATTERN = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");

    private final RoomResourceClient roomResourceClient;
    private final boolean roomValidationEnabled;

    public RoomResourceServiceValidator(
            RoomResourceClient roomResourceClient,
            @Value("${room.validation.enabled:true}") boolean roomValidationEnabled) {
        this.roomResourceClient = roomResourceClient;
        this.roomValidationEnabled = roomValidationEnabled;
    }

    /**
     * Réserve la salle d'un événement auprès du Room & Resource Service.
     * Étapes : vérification de la disponibilité puis création de la réservation liée à l'événement.
     *
     * @param evenement Événement déjà enregistré (son identifiant est transmis comme eventId)
     * @return Réservation créée, ou null si l'événement n'a pas de salle ou si l'appel distant est désactivé
     */
    public ReservationSalleResponse reserverSalle(Evenement evenement) {
        Long salleId = evenement.getSalleId();
        if (salleId == null) {
            return null;
        }
        if (!roomValidationEnabled) {
            log.warn("Réservation distante désactivée (room.validation.enabled=false) : salleId={} non réservée.", salleId);
            return null;
        }
        try {
            String debut = evenement.getDateDebut().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            String fin = evenement.getDateFin().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);

            Boolean disponible = roomResourceClient.verifierDisponibilite(salleId, debut, fin);
            if (!Boolean.TRUE.equals(disponible)) {
                throw new ConflictException("La salle " + salleId + " n'est pas disponible du " + debut + " au " + fin + ".");
            }

            ReservationSalleRequest request = new ReservationSalleRequest(
                    evenement.getDateDebut(),
                    evenement.getDateFin(),
                    "Evenement : " + evenement.getTitre(),
                    evenement.getOrganisateurId(),
                    evenement.getId(),
                    Set.of(salleId));
            ReservationSalleResponse reservation = roomResourceClient.creerReservation(request);
            log.info("Salle {} réservée pour l'événement {} (réservation {}, statut {})",
                    salleId, evenement.getId(), reservation.getId(), reservation.getStatut());
            return reservation;
        } catch (FeignException ex) {
            throw traduireErreur(ex, "la réservation de la salle " + salleId);
        }
    }

    /**
     * Annule toutes les réservations de salle encore actives rattachées à un événement.
     *
     * @param eventId Identifiant de l'événement annulé
     */
    public void annulerReservations(Long eventId) {
        if (!roomValidationEnabled) {
            log.warn("Annulation distante désactivée (room.validation.enabled=false) : réservations de l'événement {} conservées.", eventId);
            return;
        }
        try {
            List<ReservationSalleResponse> reservations = roomResourceClient.reservationsParEvenement(eventId);
            for (ReservationSalleResponse reservation : reservations) {
                if (!"ANNULEE".equals(reservation.getStatut())) {
                    roomResourceClient.annulerReservation(reservation.getId());
                    log.info("Réservation {} annulée suite à l'annulation de l'événement {}", reservation.getId(), eventId);
                }
            }
        } catch (FeignException ex) {
            throw traduireErreur(ex, "l'annulation des réservations de l'événement " + eventId);
        }
    }

    private RuntimeException traduireErreur(FeignException ex, String operation) {
        if (ex instanceof RetryableException) {
            log.error("Room & Resource injoignable pendant {} : {}", operation, ex.getMessage());
            return new ServiceUnavailableException("Le service Room & Resource est actuellement indisponible. Veuillez réessayer plus tard.");
        }
        String detail = extraireMessage(ex);
        log.warn("Erreur Room & Resource ({}) pendant {} : {}", ex.status(), operation, detail);
        return switch (ex.status()) {
            case 404 -> new BadRequestException("Salle introuvable : " + detail);
            case 409 -> new ConflictException("Réservation refusée par Room & Resource : " + detail);
            case 400 -> new BadRequestException("Réservation invalide : " + detail);
            default -> new ServiceUnavailableException("Le service Room & Resource est actuellement indisponible (code " + ex.status() + ").");
        };
    }

    private String extraireMessage(FeignException ex) {
        String body = ex.contentUTF8();
        if (body != null) {
            Matcher matcher = MESSAGE_PATTERN.matcher(body);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return ex.getMessage();
    }
}
