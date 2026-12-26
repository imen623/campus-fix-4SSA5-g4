package tn.esprit.campusfix.greencampus.service;

import java.time.LocalDate;
import org.springframework.data.domain.Page;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.dto.request.TreatAlertRequest;
import tn.esprit.campusfix.greencampus.dto.response.EcologicalAlertResponse;

public interface AlertService {
    Page<EcologicalAlertResponse> list(LocalDate date, AlertStatus statut, int page, int size);
    EcologicalAlertResponse traiter(String id, TreatAlertRequest request, String acteur);
}
