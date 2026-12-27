package tn.esprit.campusfix.greencampus.domain;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

@Document("profils_equipements")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EquipmentProfile {
    @Id
    private String id;
    private String categorie;
    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal seuilNormalKwhParHeure;
}
