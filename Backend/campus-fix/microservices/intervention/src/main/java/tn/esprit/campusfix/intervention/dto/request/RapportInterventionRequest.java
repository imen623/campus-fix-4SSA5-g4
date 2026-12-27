package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class RapportInterventionRequest {
    private LocalDateTime dateRapport;
    private String travauxEffectues;
    private String resultat;
    private String remarques;
    private EntityReferenceRequest intervention;
}
