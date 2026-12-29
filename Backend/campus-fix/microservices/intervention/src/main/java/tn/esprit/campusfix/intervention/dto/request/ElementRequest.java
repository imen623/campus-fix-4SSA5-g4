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
public class ElementRequest {
    @NotBlank(message = "La description est obligatoire")
    @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
    private String description;
}
