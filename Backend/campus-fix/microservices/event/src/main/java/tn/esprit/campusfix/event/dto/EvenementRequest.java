package tn.esprit.campusfix.event.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * DTO de requête pour la création ou la modification d'un événement.
 */
public class EvenementRequest {

    @NotBlank(message = "Le titre est obligatoire")
    @Schema(description = "Titre de l'événement", example = "Atelier Spring Boot")
    private String titre;

    @Schema(description = "Description libre (facultative)", example = "Découverte des microservices")
    private String description;

    @NotNull(message = "La date de début est obligatoire")
    @Schema(description = "Date et heure de début", example = "2027-06-10T09:00:00")
    private LocalDateTime dateDebut;

    @NotNull(message = "La date de fin est obligatoire")
    @Schema(description = "Date et heure de fin, après le début", example = "2027-06-10T12:00:00")
    private LocalDateTime dateFin;

    @Schema(description = "Identifiant de la salle dans room-resource (facultatif)", example = "1")
    private Long salleId;

    @NotNull(message = "L'identifiant de l'organisateur est obligatoire")
    @Schema(description = "Identifiant de l'organisateur", example = "1")
    private Long organisateurId;

    @NotNull(message = "La capacité maximale est obligatoire")
    @Min(value = 1, message = "La capacité maximale doit être supérieure à 0")
    @Schema(description = "Nombre maximal de participants", example = "30")
    private Integer capaciteMax;

    public EvenementRequest() {
    }

    public EvenementRequest(String titre, String description, LocalDateTime dateDebut, LocalDateTime dateFin,
                            Long salleId, Long organisateurId, Integer capaciteMax) {
        this.titre = titre;
        this.description = description;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.salleId = salleId;
        this.organisateurId = organisateurId;
        this.capaciteMax = capaciteMax;
    }

    @Schema(hidden = true)
    @AssertTrue(message = "La date de fin doit être postérieure à la date de début")
    public boolean isDateFinAfterDateDebut() {
        if (dateDebut == null || dateFin == null) {
            return true;
        }
        return dateFin.isAfter(dateDebut);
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
}
