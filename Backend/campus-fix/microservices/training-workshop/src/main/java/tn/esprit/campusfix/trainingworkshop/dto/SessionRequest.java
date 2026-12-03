package tn.esprit.campusfix.trainingworkshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.trainingworkshop.entities.ModeSession;
import tn.esprit.campusfix.trainingworkshop.entities.StatutSession;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SessionRequest {

    @NotNull(message = "L'identifiant de la formation est obligatoire")
    @Min(value = 1, message = "L'identifiant de la formation doit etre positif")
    @Schema(example = "1")
    private Long formationId;

    @NotNull(message = "La date de debut est obligatoire")
    @Schema(example = "2026-12-10")
    private LocalDate dateDebut;

    @NotNull(message = "La date de fin est obligatoire")
    @Schema(example = "2026-12-12")
    private LocalDate dateFin;

    @NotNull(message = "L'heure de debut est obligatoire")
    @Schema(example = "09:00:00")
    private LocalTime heureDebut;

    @NotNull(message = "L'heure de fin est obligatoire")
    @Schema(example = "12:00:00")
    private LocalTime heureFin;

    @NotNull(message = "L'identifiant du formateur est obligatoire")
    @Min(value = 1, message = "L'identifiant du formateur doit etre positif")
    @Schema(example = "10")
    private Long formateurId;

    @Size(max = 150, message = "Le nom du formateur ne doit pas depasser 150 caracteres")
    @Schema(example = "Amira Mansouri", description = "Optionnel: resolu via le service User si absent")
    private String formateurNom;

    @NotNull(message = "L'identifiant de la salle est obligatoire")
    @Min(value = 1, message = "L'identifiant de la salle doit etre positif")
    @Schema(example = "101")
    private Long salleId;

    @Schema(example = "1", nullable = true)
    private Long eventId;

    @NotNull(message = "Le mode de la session est obligatoire")
    @Schema(example = "PRESENTIEL")
    private ModeSession mode;

    @NotNull(message = "La capacite maximale est obligatoire")
    @Min(value = 1, message = "La capacite maximale doit etre superieure a 0")
    @Schema(example = "20")
    private Integer capaciteMax;

    @Schema(example = "OUVERTE", description = "Optionnel a la creation (PLANIFIEE par defaut)")
    private StatutSession statut;
}
