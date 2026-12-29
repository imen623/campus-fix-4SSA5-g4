package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RapportInterventionRequest {
    @NotNull(message = "La date du rapport est obligatoire")
    private LocalDateTime dateRapport;

    @NotBlank(message = "Les travaux effectues sont obligatoires")
    @Size(max = 2000, message = "Les travaux effectues ne doivent pas depasser 2000 caracteres")
    private String travauxEffectues;

    @NotBlank(message = "Le resultat est obligatoire")
    @Size(max = 2000, message = "Le resultat ne doit pas depasser 2000 caracteres")
    private String resultat;

    @Size(max = 2000, message = "Les remarques ne doivent pas depasser 2000 caracteres")
    private String remarques;

    @NotNull(message = "L'intervention est obligatoire")
    @Valid
    private EntityReferenceRequest intervention;
}
