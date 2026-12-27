package tn.esprit.campusfix.event.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.campusfix.event.client.dto.ReservationSalleRequest;
import tn.esprit.campusfix.event.client.dto.ReservationSalleResponse;

import java.util.List;

/**
 * Client Feign pour communiquer avec le microservice Room & Resource
 * enregistré dans Eureka sous le nom "room-resource".
 */
@FeignClient(name = "room-resource", configuration = RoomResourceFeignConfiguration.class)
public interface RoomResourceClient {

    /**
     * Vérifie si une ressource (salle) est libre sur un créneau.
     *
     * @param ressourceId Identifiant de la salle
     * @param debut       Début du créneau (ISO-8601, ex : 2027-06-10T09:00:00)
     * @param fin         Fin du créneau (ISO-8601)
     * @return true si la salle est disponible
     */
    @GetMapping("/api/reservations/disponibilite")
    Boolean verifierDisponibilite(@RequestParam("ressourceId") Long ressourceId,
                                  @RequestParam("debut") String debut,
                                  @RequestParam("fin") String fin);

    /**
     * Crée une réservation de salle liée à un événement.
     *
     * @param request Données de la réservation
     * @return Réservation créée
     */
    @PostMapping("/api/reservations")
    ReservationSalleResponse creerReservation(@RequestBody ReservationSalleRequest request);

    /**
     * Liste les réservations rattachées à un événement.
     *
     * @param eventId Identifiant de l'événement
     * @return Réservations de l'événement
     */
    @GetMapping("/api/reservations")
    List<ReservationSalleResponse> reservationsParEvenement(@RequestParam("eventId") Long eventId);

    /**
     * Annule une réservation (statut ANNULEE côté Room & Resource).
     *
     * @param id Identifiant de la réservation
     */
    @DeleteMapping("/api/reservations/{id}")
    void annulerReservation(@PathVariable("id") Long id);
}
