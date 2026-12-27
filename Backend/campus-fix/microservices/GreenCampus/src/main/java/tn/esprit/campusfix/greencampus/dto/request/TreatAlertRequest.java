package tn.esprit.campusfix.greencampus.dto.request;

import jakarta.validation.constraints.Size;

public record TreatAlertRequest(
        @Size(max = 1000, message = "Le commentaire ne doit pas depasser 1000 caracteres")
        String commentaire) {
}
