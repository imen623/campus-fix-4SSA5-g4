package tn.esprit.campusfix.event.messaging;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Message d'événement publié dans RabbitMQ lorsqu'une inscription est créée.
 */
public class EventRegistrationCreatedEvent implements Serializable {

    private Long eventId;
    private Long utilisateurId;
    private LocalDateTime dateParticipation;
    private String titre;

    public EventRegistrationCreatedEvent() {
    }

    public EventRegistrationCreatedEvent(Long eventId, Long utilisateurId, LocalDateTime dateParticipation, String titre) {
        this.eventId = eventId;
        this.utilisateurId = utilisateurId;
        this.dateParticipation = dateParticipation;
        this.titre = titre;
    }

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public LocalDateTime getDateParticipation() {
        return dateParticipation;
    }

    public void setDateParticipation(LocalDateTime dateParticipation) {
        this.dateParticipation = dateParticipation;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    @Override
    public String toString() {
        return "EventRegistrationCreatedEvent{" +
                "eventId=" + eventId +
                ", utilisateurId=" + utilisateurId +
                ", dateParticipation=" + dateParticipation +
                ", titre='" + titre + '\'' +
                '}';
    }
}
