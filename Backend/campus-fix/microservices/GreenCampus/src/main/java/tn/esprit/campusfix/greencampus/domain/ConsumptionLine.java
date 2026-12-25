package tn.esprit.campusfix.greencampus.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

public record ConsumptionLine(
        Long evenementId,
        String evenementTitre,
        Long reservationId,
        Long equipementId,
        String equipementNom,
        String categorie,
        List<Long> salleIds,
        LocalDateTime debut,
        LocalDateTime fin,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal dureeHeures,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal consommationSimuleeKwh,
        @Field(targetType = FieldType.DECIMAL128) BigDecimal seuilNormalKwh) {

    public ConsumptionLine {
        salleIds = salleIds == null ? List.of() : List.copyOf(salleIds);
    }

    public boolean depassement() {
        return consommationSimuleeKwh.compareTo(seuilNormalKwh) > 0;
    }
}
