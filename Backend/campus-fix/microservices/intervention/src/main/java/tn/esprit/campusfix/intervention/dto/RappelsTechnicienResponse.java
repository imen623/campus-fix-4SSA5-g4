package tn.esprit.campusfix.intervention.dto;

import java.time.LocalDateTime;
import java.util.List;

public record RappelsTechnicienResponse(Long technicienId, LocalDateTime dateConsultation,
        List<RappelInterventionResponse> enRetard, List<RappelInterventionResponse> aujourdhui) {
}
