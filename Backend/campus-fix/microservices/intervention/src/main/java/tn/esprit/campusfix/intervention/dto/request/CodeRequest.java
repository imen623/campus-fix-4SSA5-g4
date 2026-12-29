package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CodeRequest {
    @NotBlank(message = "La valeur du code est obligatoire")
    @Size(max = 255, message = "La valeur du code ne doit pas depasser 255 caracteres")
    private String valeur;

    @NotBlank(message = "La description est obligatoire")
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
    private String description;
}
