package tn.esprit.campusfix.trainingworkshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InscriptionRequest {

    @NotNull(message = "L'identifiant de la session est obligatoire")
    @Min(value = 1, message = "L'identifiant de la session doit etre positif")
    @Schema(example = "1")
    private Long sessionId;

    @NotNull(message = "L'identifiant de l'utilisateur est obligatoire")
    @Min(value = 1, message = "L'identifiant de l'utilisateur doit etre positif")
    @Schema(example = "5")
    private Long userId;
}
