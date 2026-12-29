package tn.esprit.campusfix.lostfound.dto.request;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReclamationRequestDTO {

    @NotNull(message = "L'identifiant de la déclaration est obligatoire")
    @Positive(message = "L'identifiant de la déclaration doit être positif")
    private Long declarationId;

    // Facultatif : deduit du JWT. Seul un ADMIN peut designer un autre utilisateur.
    @Positive(message = "L'identifiant de l'utilisateur doit être positif")
    private Long userId;

    @Size(max = 2000, message = "Le message ne peut pas dépasser 2000 caractères")
    private String message;
}
