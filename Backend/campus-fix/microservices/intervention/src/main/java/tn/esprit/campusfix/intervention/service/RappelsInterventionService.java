package tn.esprit.campusfix.intervention.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.dto.RappelInterventionResponse;
import tn.esprit.campusfix.intervention.dto.RappelsTechnicienResponse;
import tn.esprit.campusfix.intervention.repository.InterventionRepository;

@Service
@RequiredArgsConstructor
public class RappelsInterventionService {
    private final TechnicienConnecteService technicienConnecteService;
    private final InterventionRepository interventionRepository;
    private final Clock interventionClock;

    public RappelsTechnicienResponse consulterMesRappels(Jwt jwt) {
        Long technicienId = technicienConnecteService.recupererTechnicienConnecte(jwt);
        LocalDateTime maintenant = LocalDateTime.now(interventionClock);
        LocalDateTime finJournee = maintenant.toLocalDate().plusDays(1).atStartOfDay();
        List<Intervention> interventions = interventionRepository
                .findByTechnicienAffecteIdAndStatutAndDatePlanifieeBeforeOrderByDatePlanifieeAsc(
                        technicienId, StatutIntervention.PLANIFIEE, finJournee);

        List<RappelInterventionResponse> enRetard = new ArrayList<>();
        List<RappelInterventionResponse> aujourdhui = new ArrayList<>();
        for (Intervention intervention : interventions) {
            RappelInterventionResponse rappel = new RappelInterventionResponse(intervention.getId(),
                    intervention.getDescription(), intervention.getSignalementId(), intervention.getDatePlanifiee());
            if (intervention.getDatePlanifiee().isBefore(maintenant)) {
                enRetard.add(rappel);
            } else {
                aujourdhui.add(rappel);
            }
        }
        return new RappelsTechnicienResponse(technicienId, maintenant, enRetard, aujourdhui);
    }
}
