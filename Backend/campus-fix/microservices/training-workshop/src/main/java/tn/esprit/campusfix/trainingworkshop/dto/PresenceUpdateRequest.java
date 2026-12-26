package tn.esprit.campusfix.trainingworkshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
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
public class PresenceUpdateRequest {

    @Schema(example = "2026-12-02", description = "Optionnel: date de seance si modifiee")
    private LocalDate dateSeance;

    @NotNull(message = "Le statut de presence est obligatoire")
    @Schema(example = "RETARD")
    private StatutPresence statut;

    @Size(max = 500, message = "La remarque ne doit pas depasser 500 caracteres")
    @Schema(example = "Arrive avec 10 minutes de retard")
    private String remarque;
}
