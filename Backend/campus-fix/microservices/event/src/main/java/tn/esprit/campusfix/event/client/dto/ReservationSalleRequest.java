package tn.esprit.campusfix.event.client.dto;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Corps de la requête envoyée au Room & Resource Service pour réserver une salle.
 */
public class ReservationSalleRequest {

    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private String motif;
    private Long userId;
    private Long eventId;
    private Set<Long> ressourceIds;

    public ReservationSalleRequest() {
    }

    public ReservationSalleRequest(LocalDateTime dateDebut, LocalDateTime dateFin, String motif,
                                   Long userId, Long eventId, Set<Long> ressourceIds) {
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.motif = motif;
        this.userId = userId;
        this.eventId = eventId;
        this.ressourceIds = ressourceIds;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDateTime dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDateTime dateFin) {
        this.dateFin = dateFin;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public Set<Long> getRessourceIds() {
        return ressourceIds;
    }

    public void setRessourceIds(Set<Long> ressourceIds) {
        this.ressourceIds = ressourceIds;
    }
}
