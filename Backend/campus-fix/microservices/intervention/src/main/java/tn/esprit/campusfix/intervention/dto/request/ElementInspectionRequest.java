package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ElementInspectionRequest {
    @NotBlank(message = "La valeur est obligatoire")
    @Size(max = 2000, message = "La valeur ne doit pas depasser 2000 caracteres")
    private String valeur;

    @NotNull(message = "La conformite est obligatoire")
    private Boolean conformite;

    @Size(max = 2000, message = "La remarque ne doit pas depasser 2000 caracteres")
    private String remarque;

    @NotNull(message = "L'inspection est obligatoire")
    @Valid
    private EntityReferenceRequest inspection;

    @NotNull(message = "L'element est obligatoire")
    @Valid
    private EntityReferenceRequest element;

    @NotNull(message = "Le code est obligatoire")
    @Valid
    private EntityReferenceRequest code;
}
