package tn.esprit.campusfix.event.dto;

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
    private String titre;

    private String description;

    @NotNull(message = "La date de début est obligatoire")
    private LocalDateTime dateDebut;

    @NotNull(message = "La date de fin est obligatoire")
    private LocalDateTime dateFin;

    @NotNull(message = "L'identifiant du club est obligatoire")
    private Long clubId;

    private Long salleId;

    @NotNull(message = "L'identifiant de l'organisateur est obligatoire")
    private Long organisateurId;

    @NotNull(message = "La capacité maximale est obligatoire")
    @Min(value = 1, message = "La capacité maximale doit être supérieure à 0")
    private Integer capaciteMax;

    public EvenementRequest() {
    }

    public EvenementRequest(String titre, String description, LocalDateTime dateDebut, LocalDateTime dateFin,
                            Long clubId, Long salleId, Long organisateurId, Integer capaciteMax) {
        this.titre = titre;
        this.description = description;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.clubId = clubId;
        this.salleId = salleId;
        this.organisateurId = organisateurId;
        this.capaciteMax = capaciteMax;
    }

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

    public Long getClubId() {
        return clubId;
    }

    public void setClubId(Long clubId) {
        this.clubId = clubId;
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
