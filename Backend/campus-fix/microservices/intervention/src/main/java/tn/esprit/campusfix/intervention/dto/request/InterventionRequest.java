package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class InterventionRequest {
    @NotNull(message = "La date planifiee est obligatoire")
    private LocalDateTime datePlanifiee;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private StatutIntervention statut = StatutIntervention.PLANIFIEE;

    @NotBlank(message = "La description est obligatoire")
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
    private String description;

    @NotNull(message = "Le signalement est obligatoire")
    @Positive(message = "L'identifiant du signalement doit etre positif")
    private Long signalementId;

    @NotNull(message = "L'equipement est obligatoire")
    @Positive(message = "L'identifiant de l'equipement doit etre positif")
    private Long equipementId;

    @NotNull(message = "Le demandeur est obligatoire")
    @Positive(message = "L'identifiant du demandeur doit etre positif")
    private Long demandeurId;

    @Positive(message = "L'identifiant du technicien doit etre positif")
    private Long technicienAffecteId;
}
