package tn.esprit.campusfix.lostfound.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;
import tn.esprit.campusfix.lostfound.entity.CategorieObjet;
import tn.esprit.campusfix.lostfound.entity.TypeDeclaration;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeclarationRequestDTO {

    @NotBlank(message = "Le titre est obligatoire")
    @Size(max = 150, message = "Le titre ne peut pas dépasser 150 caractères")
    private String titre;

    @Size(max = 2000, message = "La description ne peut pas dépasser 2000 caractères")
    private String description;

    @NotNull(message = "La catégorie est obligatoire")
    private CategorieObjet categorie;

    @NotNull(message = "Le type de déclaration est obligatoire (PERDU ou TROUVE)")
    private TypeDeclaration typeDeclaration;

    // Facultatif : deduit du JWT. Seul un ADMIN peut designer un autre utilisateur.
    @Positive(message = "L'identifiant de l'utilisateur doit être positif")
    private Long userId;

    @Positive(message = "L'identifiant de la salle doit être positif")
    private Long salleId;

    @Positive(message = "L'identifiant de l'événement doit être positif")
    private Long eventId;

    @Size(max = 200, message = "Le lieu ne peut pas dépasser 200 caractères")
    private String lieu;

    @PastOrPresent(message = "La date de perte ou de découverte ne peut pas être dans le futur")
    private LocalDate dateEvenement;

    @Size(max = 500, message = "L'URL de l'image ne peut pas dépasser 500 caractères")
    private String imageUrl;
}
