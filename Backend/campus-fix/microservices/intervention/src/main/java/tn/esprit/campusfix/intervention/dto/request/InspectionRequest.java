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
import tn.esprit.campusfix.intervention.domain.ResultatInspection;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class InspectionRequest {
    @NotNull(message = "La date d'inspection est obligatoire")
    private LocalDateTime dateInspection;

    @NotBlank(message = "La description est obligatoire")
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
    private String description;

    @NotNull(message = "Le resultat de l'inspection est obligatoire")
    private ResultatInspection resultat;

    @NotNull(message = "L'intervention est obligatoire")
    @Valid
    private EntityReferenceRequest intervention;
}
