package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ElementInspectionRequest {
    private String valeur;
    private Boolean conformite;
    private String remarque;
    private EntityReferenceRequest inspection;
    private EntityReferenceRequest element;
    private EntityReferenceRequest code;
}
