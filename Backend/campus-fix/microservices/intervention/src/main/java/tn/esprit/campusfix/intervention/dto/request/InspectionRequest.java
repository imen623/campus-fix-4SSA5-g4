package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
    private LocalDateTime dateInspection;
    private String description;
    private ResultatInspection resultat;
    private EntityReferenceRequest intervention;
}
