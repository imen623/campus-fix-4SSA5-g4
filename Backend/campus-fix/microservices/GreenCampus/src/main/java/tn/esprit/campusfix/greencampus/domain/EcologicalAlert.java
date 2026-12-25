package tn.esprit.campusfix.greencampus.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document("alertes_ecologiques")
@CompoundIndexes({
        @CompoundIndex(name = "date_statut", def = "{'date': -1, 'statut': 1, 'creeLe': -1, '_id': 1}"),
        @CompoundIndex(name = "statut_date", def = "{'statut': 1, 'date': -1, 'creeLe': -1, '_id': 1}")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EcologicalAlert {
    @Id
    private String id;
    @Indexed
    private String bilanId;
    private LocalDate date;
    private Long evenementId;
    private Long reservationId;
    private Long equipementId;
    private String equipementNom;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal consommationSimuleeKwh;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal seuilNormalKwh;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal depassementKwh;
    @Builder.Default
    private AlertStatus statut = AlertStatus.OUVERTE;
    private String commentaire;
    private Instant creeLe;
    private Instant traiteeLe;
    private String traiteePar;
}
