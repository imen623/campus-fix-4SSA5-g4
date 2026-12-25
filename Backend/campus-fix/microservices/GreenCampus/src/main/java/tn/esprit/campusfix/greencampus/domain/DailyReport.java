package tn.esprit.campusfix.greencampus.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document("bilans_journaliers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyReport {
    @Id
    private String id;
    @Indexed
    private LocalDate date;
    private Instant importeLe;
    private String importePar;
    @Builder.Default
    private String origineDonnees = "SIMULEE";
    @Builder.Default
    private List<ConsumptionLine> lignes = List.of();
    @Builder.Default
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal totalConsommationKwh = BigDecimal.ZERO;
    @Builder.Default
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal totalSeuilKwh = BigDecimal.ZERO;
    private int nbAlertes;
}
