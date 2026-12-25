package tn.esprit.campusfix.greencampus.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;

class ConsumptionLineTests {
    @ParameterizedTest
    @CsvSource({"0.500,0.50,false", "0.49,0.50,false", "0.500001,0.50,true"})
    void alertOnlyWhenConsumptionStrictlyExceedsTheThreshold(String consumption, String threshold, boolean expected) {
        LocalDateTime start = LocalDateTime.of(2026, 12, 20, 9, 0);
        ConsumptionLine line = new ConsumptionLine(1L, "Atelier", 2L, 3L, "PC", "INFORMATIQUE", List.of(4L),
                start, start.plusHours(1), BigDecimal.ONE, new BigDecimal(consumption), new BigDecimal(threshold));

        assertThat(line.depassement()).isEqualTo(expected);
        assertThat(new GreenCampusMapper().toResponse(line).depassement()).isEqualTo(expected);
    }
}
