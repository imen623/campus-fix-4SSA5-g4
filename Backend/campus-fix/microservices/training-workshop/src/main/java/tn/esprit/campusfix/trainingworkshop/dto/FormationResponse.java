package tn.esprit.campusfix.trainingworkshop.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.Formation;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FormationResponse {

    private Long id;
    private String titre;
    private String description;
    private CategorieFormation categorie;
    private NiveauFormation niveau;
    private Integer dureeHeures;
    private StatutFormation statut;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static FormationResponse fromEntity(Formation formation) {
        return new FormationResponse(
                formation.getId(),
                formation.getTitre(),
                formation.getDescription(),
                formation.getCategorie(),
                formation.getNiveau(),
                formation.getDureeHeures(),
                formation.getStatut(),
                formation.getCreatedAt(),
                formation.getUpdatedAt()
        );
    }
}
