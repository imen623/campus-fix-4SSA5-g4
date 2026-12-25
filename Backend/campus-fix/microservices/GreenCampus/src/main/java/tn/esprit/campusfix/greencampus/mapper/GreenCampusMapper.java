package tn.esprit.campusfix.greencampus.mapper;

import org.springframework.stereotype.Component;
import tn.esprit.campusfix.greencampus.domain.ConsumptionLine;
import tn.esprit.campusfix.greencampus.domain.DailyReport;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;
import tn.esprit.campusfix.greencampus.domain.EquipmentProfile;
import tn.esprit.campusfix.greencampus.dto.response.ConsumptionLineResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportResponse;
import tn.esprit.campusfix.greencampus.dto.response.DailyReportSummaryResponse;
import tn.esprit.campusfix.greencampus.dto.response.EcologicalAlertResponse;
import tn.esprit.campusfix.greencampus.dto.response.EquipmentProfileResponse;

@Component
public class GreenCampusMapper {
    public EquipmentProfileResponse toResponse(EquipmentProfile entity) {
        return new EquipmentProfileResponse(entity.getId(), entity.getCategorie(), entity.getSeuilNormalKwhParHeure());
    }

    public ConsumptionLineResponse toResponse(ConsumptionLine line) {
        return new ConsumptionLineResponse(line.evenementId(), line.evenementTitre(), line.reservationId(),
                line.equipementId(), line.equipementNom(), line.categorie(), line.salleIds(), line.debut(),
                line.fin(), line.dureeHeures(), line.consommationSimuleeKwh(), line.seuilNormalKwh(), line.depassement());
    }

    public DailyReportResponse toResponse(DailyReport entity) {
        return new DailyReportResponse(entity.getId(), entity.getDate(), entity.getImporteLe(), entity.getImportePar(),
                entity.getOrigineDonnees(), entity.getLignes().stream().map(this::toResponse).toList(),
                entity.getTotalConsommationKwh(), entity.getTotalSeuilKwh(), entity.getNbAlertes());
    }

    public DailyReportSummaryResponse toSummaryResponse(DailyReport entity) {
        return new DailyReportSummaryResponse(entity.getId(), entity.getDate(), entity.getImporteLe(), entity.getImportePar(),
                entity.getOrigineDonnees(), entity.getLignes().size(), entity.getTotalConsommationKwh(),
                entity.getTotalSeuilKwh(), entity.getNbAlertes());
    }

    public EcologicalAlertResponse toResponse(EcologicalAlert entity) {
        return new EcologicalAlertResponse(entity.getId(), entity.getBilanId(), entity.getDate(), entity.getEvenementId(),
                entity.getReservationId(), entity.getEquipementId(), entity.getEquipementNom(),
                entity.getConsommationSimuleeKwh(), entity.getSeuilNormalKwh(), entity.getDepassementKwh(),
                entity.getStatut(), entity.getCommentaire(), entity.getCreeLe(), entity.getTraiteeLe(), entity.getTraiteePar());
    }
}
