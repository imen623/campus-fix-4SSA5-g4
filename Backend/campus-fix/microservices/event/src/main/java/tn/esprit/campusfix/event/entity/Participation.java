package tn.esprit.campusfix.event.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

/**
 * Entité représentant une inscription/participation d'un utilisateur à un événement.
 * Comprend une contrainte d'unicité sur le couple (evenement_id, utilisateur_id).
 */
@Entity
@Table(
    name = "participations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_evenement_utilisateur", columnNames = {"evenement_id", "utilisateur_id"})
    }
)
public class Participation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evenement_id", nullable = false)
    private Long evenementId;

    @Column(name = "utilisateur_id", nullable = false)
    private Long utilisateurId;

    @Column(name = "date_participation", nullable = false)
    private LocalDateTime dateParticipation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutParticipation statut;

    public Participation() {
    }

    public Participation(Long id, Long evenementId, Long utilisateurId, LocalDateTime dateParticipation, StatutParticipation statut) {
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
