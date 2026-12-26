package tn.esprit.campusfix.trainingworkshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.trainingworkshop.entities.StatutPresence;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PresenceRequest {

    @NotNull(message = "L'identifiant de l'inscription est obligatoire")
    @Min(value = 1, message = "L'identifiant de l'inscription doit etre positif")
    @Schema(example = "1")
    private Long inscriptionId;

    @NotNull(message = "La date de la seance est obligatoire")
    @Schema(example = "2026-12-02")
    private LocalDate dateSeance;

    @NotNull(message = "Le statut de presence est obligatoire")
    @Schema(example = "PRESENT")
    private StatutPresence statut;

    @Size(max = 500, message = "La remarque ne doit pas depasser 500 caracteres")
    @Schema(example = "Participation active")
    private String remarque;
}
