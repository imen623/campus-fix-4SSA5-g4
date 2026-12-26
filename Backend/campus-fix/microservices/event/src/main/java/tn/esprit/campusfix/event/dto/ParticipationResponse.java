package tn.esprit.campusfix.event.dto;

import tn.esprit.campusfix.event.entity.StatutParticipation;

import java.time.LocalDateTime;

/**
 * DTO de réponse représentant une participation à un événement.
 */
public class ParticipationResponse {

    private Long id;
    private Long evenementId;
    private Long utilisateurId;
    private LocalDateTime dateParticipation;
    private StatutParticipation statut;

    public ParticipationResponse() {
    }

    public ParticipationResponse(Long id, Long evenementId, Long utilisateurId, LocalDateTime dateParticipation, StatutParticipation statut) {
        this.id = id;
        this.evenementId = evenementId;
        this.utilisateurId = utilisateurId;
        this.dateParticipation = dateParticipation;
        this.statut = statut;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getEvenementId() {
        return evenementId;
    }

    public void setEvenementId(Long evenementId) {
        this.evenementId = evenementId;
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

    public StatutParticipation getStatut() {
        return statut;
    }

    public void setStatut(StatutParticipation statut) {
        this.statut = statut;
    }
}
