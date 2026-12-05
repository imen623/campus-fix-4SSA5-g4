package tn.esprit.campusfix.event.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClubRequest(
        @NotBlank(message = "Le nom du club est obligatoire")
        @Size(max = 255, message = "Le nom du club ne doit pas depasser 255 caracteres")
        String nom,
        @Size(max = 2000, message = "La description ne doit pas depasser 2000 caracteres")
        String description) {
}
