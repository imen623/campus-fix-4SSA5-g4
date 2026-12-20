package tn.esprit.campusfix.intervention.service;
import tn.esprit.campusfix.intervention.domain.Intervention;
import tn.esprit.campusfix.intervention.domain.StatutIntervention;
import tn.esprit.campusfix.intervention.dto.TechnicienResponse;
import java.util.List;

public interface InterventionService {
    List<Intervention> retrieveAllInterventions();
    Intervention retrieveIntervention(Long id);
    TechnicienResponse retrieveTechnicien(Long interventionId);
    void afficherAlertesEtRappels();
    Intervention addIntervention(Intervention valeur);
    Intervention modifyIntervention(Long id, Intervention valeur);
    void removeIntervention(Long id);

List<Intervention> retrieveByTechnicien(Long technicienId);
List<Intervention> retrieveBySignalement(Long signalementId);
Intervention changerStatut(Long id, StatutIntervention statut);
Intervention prendreEnCharge(Long id, Long technicienId);

}
