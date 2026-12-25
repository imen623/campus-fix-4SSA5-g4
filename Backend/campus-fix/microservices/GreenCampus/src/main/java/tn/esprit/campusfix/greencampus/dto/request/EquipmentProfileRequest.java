package tn.esprit.campusfix.greencampus.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record EquipmentProfileRequest(
        @NotBlank(message = "La categorie est obligatoire")
        @Size(max = 100, message = "La categorie ne doit pas depasser 100 caracteres")
        String categorie,
        @NotNull(message = "Le seuil normal est obligatoire")
        @DecimalMin(value = "0", inclusive = false, message = "Le seuil normal doit etre strictement positif")
        @Digits(integer = 9, fraction = 6, message = "Le seuil doit comporter au plus 9 chiffres entiers et 6 decimales")
        BigDecimal seuilNormalKwhParHeure) {
}
