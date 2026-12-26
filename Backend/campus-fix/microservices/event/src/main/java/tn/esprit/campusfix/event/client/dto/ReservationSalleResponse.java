package tn.esprit.campusfix.event.client.dto;

/**
 * Informations essentielles d'une réservation renvoyées par le Room & Resource Service.
 * Les autres champs de la réponse sont ignorés.
 */
public class ReservationSalleResponse {

    private Long id;
    private String statut;
    private Long eventId;

    public ReservationSalleResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }
}
