package tn.esprit.campusfix.greencampus.dto.response;

import java.math.BigDecimal;

public record EquipmentProfileResponse(String id, String categorie, BigDecimal seuilNormalKwhParHeure) {
}
