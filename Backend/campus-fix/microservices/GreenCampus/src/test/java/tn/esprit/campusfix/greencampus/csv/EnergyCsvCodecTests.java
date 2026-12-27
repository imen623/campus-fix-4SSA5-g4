package tn.esprit.campusfix.greencampus.csv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import tn.esprit.campusfix.greencampus.exception.ApiException;

class EnergyCsvCodecTests {
    private final EnergyCsvCodec codec = new EnergyCsvCodec();
    private final EnergyCsvRow row = new EnergyCsvRow(LocalDate.of(2026, 12, 20), 10L, 20L, 30L,
            "VIDÉOPROJECTEUR", LocalDateTime.parse("2026-12-20T08:00"),
            LocalDateTime.parse("2026-12-20T12:00"), number("4"), number("1.2"), number("1"), "SIMULEE");

    @Test
    void roundTripsUtf8WithOptionalBomAndCanonicalNumbers() {
        String exported = new String(codec.write(List.of(row)), StandardCharsets.UTF_8);

        assertThat(codec.read(("\uFEFF" + exported).getBytes(StandardCharsets.UTF_8))).containsExactly(row);
        assertThat(exported).contains("VIDÉOPROJECTEUR", "SIMULEE", "1.200000");
    }

    @Test
    void protectsSpreadsheetFormulaCellsWithoutChangingTheImportedCategory() {
        EnergyCsvRow formula = new EnergyCsvRow(row.date(), row.evenementId(), row.reservationId(), row.equipementId(),
                "=2+2", row.debut(), row.fin(), row.dureeHeures(), row.consommationSimuleeKwh(), row.seuilNormalKwh(), row.origine());

        byte[] exported = codec.write(List.of(formula));

        assertThat(new String(exported, StandardCharsets.UTF_8)).contains("'=2+2");
        assertThat(codec.read(exported)).containsExactly(formula);
    }

    @Test
    void acceptsAHeaderOnlyFileForADayWithoutReservations() {
        assertThat(codec.read(codec.write(List.of()))).isEmpty();
    }

    @Test
    void refusesDuplicateReservationEquipmentRows() {
        assertBadRequest(codec.write(List.of(row, row)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"NaN", "Infinity", "-1", "1e3", "0,5", "1.1234567", ""})
    void refusesInvalidConsumptionNumbers(String value) {
        String text = text().replace("1.200000", value);
        assertBadRequest(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void refusesZeroThresholdAndAnUnlabelledOrigin() {
        assertBadRequest(text().replace("1.000000", "0.000000").getBytes(StandardCharsets.UTF_8));
        assertBadRequest(text().replace("SIMULEE", "REELLE").getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void refusesWrongHeadersMalformedQuotingAndNonUtf8() {
        assertBadRequest(text().replaceFirst("evenementId", "eventId").getBytes(StandardCharsets.UTF_8));
        assertBadRequest((text() + "\"unclosed").getBytes(StandardCharsets.UTF_8));
        assertBadRequest(new byte[] {(byte) 0xC3, (byte) 0x28});
    }

    @Test
    void enforcesSizeAndRowLimitsBeforeImport() {
        assertThatThrownBy(() -> codec.read(new byte[EnergyCsvCodec.MAX_FILE_BYTES + 1]))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE));
        assertThatThrownBy(() -> codec.write(Collections.nCopies(EnergyCsvCodec.MAX_ROWS + 1, row)))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private String text() {
        return new String(codec.write(List.of(row)), StandardCharsets.UTF_8);
    }

    private void assertBadRequest(byte[] content) {
        assertThatThrownBy(() -> codec.read(content)).isInstanceOfSatisfying(ApiException.class,
                exception -> assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    private BigDecimal number(String value) {
        return new BigDecimal(value).setScale(6);
    }
}
