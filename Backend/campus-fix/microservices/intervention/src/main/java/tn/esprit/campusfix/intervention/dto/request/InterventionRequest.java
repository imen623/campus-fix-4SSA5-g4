package tn.esprit.campusfix.intervention.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class InterventionRequest {
    private LocalDateTime datePlanifiee;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private StatutIntervention statut = StatutIntervention.PLANIFIEE;
    private String description;
    private Long signalementId;
    private Long equipementId;
    private Long demandeurId;
    private Long technicienAffecteId;
}
