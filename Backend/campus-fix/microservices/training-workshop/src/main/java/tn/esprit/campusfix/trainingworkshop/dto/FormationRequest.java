package tn.esprit.campusfix.trainingworkshop.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tn.esprit.campusfix.trainingworkshop.entities.CategorieFormation;
import tn.esprit.campusfix.trainingworkshop.entities.NiveauFormation;
import tn.esprit.campusfix.trainingworkshop.entities.StatutFormation;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FormationRequest {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 150, message = "Le titre ne doit pas depasser 150 caracteres")
    @Schema(example = "Introduction a Spring Cloud")
    private String titre;

    @Schema(example = "Atelier pratique sur les microservices avec Spring Boot et Eureka")
    private String description;

    @NotNull(message = "La categorie est obligatoire")
    @Schema(example = "OUTILS")
    private CategorieFormation categorie;

    @NotNull(message = "Le niveau est obligatoire")
    @Schema(example = "INTERMEDIAIRE")
    private NiveauFormation niveau;

    @NotNull(message = "La duree en heures est obligatoire")
    @Min(value = 1, message = "La duree doit etre d'au moins 1 heure")
    @Schema(example = "12")
    private Integer dureeHeures;

    @Schema(example = "ACTIVE", description = "Optionnel a la creation (ACTIVE par defaut)")
    private StatutFormation statut;
}
