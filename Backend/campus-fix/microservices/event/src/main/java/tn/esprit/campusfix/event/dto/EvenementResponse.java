package tn.esprit.campusfix.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.campusfix.event.entity.StatutEvenement;

import java.time.LocalDateTime;

/**
 * DTO de réponse représentant un événement.
 */
public class EvenementResponse {

    @Schema(description = "Identifiant de l'événement", example = "1")
    private Long id;
    @Schema(description = "Titre de l'événement", example = "Atelier Spring Boot")
    private String titre;
    @Schema(description = "Description libre (facultative)", example = "Découverte des microservices")
    private String description;
    @Schema(description = "Date et heure de début", example = "2027-06-10T09:00:00")
    private LocalDateTime dateDebut;
    @Schema(description = "Date et heure de fin, après le début", example = "2027-06-10T12:00:00")
    private LocalDateTime dateFin;
    @Schema(description = "Identifiant de la salle dans room-resource (facultatif)", example = "1")
    private Long salleId;
    @Schema(description = "Identifiant de l'organisateur", example = "1")
    private Long organisateurId;
    @Schema(description = "Nombre maximal de participants", example = "30")
    private Integer capaciteMax;
    @Schema(description = "Statut de l'événement", example = "PUBLIE")
    private StatutEvenement statut;

    public EvenementResponse() {
    }

    public EvenementResponse(Long id, String titre, String description, LocalDateTime dateDebut, LocalDateTime dateFin,
                             Long salleId, Long organisateurId, Integer capaciteMax, StatutEvenement statut) {
        this.id = id;
        this.titre = titre;
        this.description = description;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.salleId = salleId;
        this.organisateurId = organisateurId;
        this.capaciteMax = capaciteMax;
        this.statut = statut;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public Long getSalleId() {
        return salleId;
    }

    public void setSalleId(Long salleId) {
        this.salleId = salleId;
    }

    public Long getOrganisateurId() {
        return organisateurId;
    }

    public void setOrganisateurId(Long organisateurId) {
        this.organisateurId = organisateurId;
    }

    public Integer getCapaciteMax() {
        return capaciteMax;
    }

    public void setCapaciteMax(Integer capaciteMax) {
        this.capaciteMax = capaciteMax;
    }

    public StatutEvenement getStatut() {
        return statut;
    }

    public void setStatut(StatutEvenement statut) {
        this.statut = statut;
    }
}
