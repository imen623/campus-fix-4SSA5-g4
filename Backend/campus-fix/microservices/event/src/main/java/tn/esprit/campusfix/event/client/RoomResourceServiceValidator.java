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
     * @param eventId Identifiant de l'événement annulé ou supprimé
     */
    public void annulerReservations(Long eventId) {
        if (!roomValidationEnabled) {
            log.warn("Annulation distante désactivée (room.validation.enabled=false) : réservations de l'événement {} conservées.", eventId);
            return;
        }
        try {
            annuler(reservationsActives(eventId));
        } catch (FeignException ex) {
            throw traduireErreur(ex, "l'annulation des réservations de l'événement " + eventId);
        }
    }

    /**
     * Remplace la réservation d'un événement dont la salle ou le créneau a changé.
     * La nouvelle salle est réservée avant de libérer l'ancienne : en cas de refus, rien n'est perdu.
     *
     * @param ancien  Salle et créneau avant la modification
     * @param nouveau Événement modifié (sans salle, les réservations sont seulement annulées)
     */
    public void remplacerReservation(Evenement ancien, Evenement nouveau) {
        if (!roomValidationEnabled) {
            log.warn("Réservation distante désactivée (room.validation.enabled=false) : réservation de l'événement {} inchangée.", nouveau.getId());
            return;
        }
        String operation = "la modification de la réservation de l'événement " + nouveau.getId();
        List<ReservationSalleResponse> anciennes;
        try {
            anciennes = reservationsActives(nouveau.getId());
            if (bloqueSonPropreCreneau(anciennes, ancien, nouveau)) {
                // La réservation confirmée de l'événement ferait refuser le nouveau créneau : la libérer d'abord.
                annuler(anciennes);
                reserverOuRestaurer(ancien, nouveau);
                return;
            }
        } catch (FeignException ex) {
            throw traduireErreur(ex, operation);
        }

        ReservationSalleResponse nouvelle = reserverSalle(nouveau);
        try {
            annuler(anciennes);
        } catch (FeignException ex) {
            if (nouvelle != null) {
                annulerSansEchec(nouvelle);
            }
            throw traduireErreur(ex, operation);
        }
    }

    private void reserverOuRestaurer(Evenement ancien, Evenement nouveau) {
        try {
            reserverSalle(nouveau);
        } catch (RuntimeException refus) {
            try {
                // Recréée au statut EN_ATTENTE : elle devra être confirmée de nouveau.
                reserverSalle(ancien);
            } catch (RuntimeException ex) {
                log.error("Ancienne réservation de l'événement {} non restaurée : {}", ancien.getId(), ex.getMessage());
            }
            throw refus;
        }
    }

    /** Room & Resource ne refuse un créneau que s'il chevauche une réservation CONFIRMEE de la même salle. */
    private static boolean bloqueSonPropreCreneau(List<ReservationSalleResponse> anciennes,
                                                  Evenement ancien, Evenement nouveau) {
        return nouveau.getSalleId() != null
                && nouveau.getSalleId().equals(ancien.getSalleId())
                && ancien.getDateDebut().isBefore(nouveau.getDateFin())
                && ancien.getDateFin().isAfter(nouveau.getDateDebut())
                && anciennes.stream().anyMatch(reservation -> "CONFIRMEE".equals(reservation.getStatut()));
    }

    private List<ReservationSalleResponse> reservationsActives(Long eventId) {
        return roomResourceClient.reservationsParEvenement(eventId).stream()
                .filter(reservation -> !"ANNULEE".equals(reservation.getStatut()))
                .toList();
    }

    private void annuler(List<ReservationSalleResponse> reservations) {
        for (ReservationSalleResponse reservation : reservations) {
            roomResourceClient.annulerReservation(reservation.getId());
            log.info("Réservation {} annulée", reservation.getId());
        }
    }

    private void annulerSansEchec(ReservationSalleResponse reservation) {
        try {
            roomResourceClient.annulerReservation(reservation.getId());
        } catch (FeignException ex) {
            log.error("Réservation {} à annuler manuellement dans Room & Resource : {}", reservation.getId(), ex.getMessage());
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
