package tn.esprit.campusfix.trainingworkshop.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.esprit.campusfix.trainingworkshop.dto.FormationRequest;
import tn.esprit.campusfix.trainingworkshop.dto.FormationResponse;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;

public interface IFormationService {

    FormationResponse createFormation(FormationRequest request);

    Page<FormationResponse> getFormations(
            CategorieFormation categorie,
            NiveauFormation niveau,
            StatutFormation statut,
            Pageable pageable);

    FormationResponse getFormationById(Long id);

    FormationResponse updateFormation(Long id, FormationRequest request);

    void deleteFormation(Long id);
}
