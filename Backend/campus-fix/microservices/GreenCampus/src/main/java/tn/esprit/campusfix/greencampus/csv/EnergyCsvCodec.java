package tn.esprit.campusfix.greencampus.csv;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.greencampus.exception.ApiException;

/** Strict CSV contract. Business names are obtained from the source services, never trusted from the file. */
@Component
public class EnergyCsvCodec {
    public static final int MAX_FILE_BYTES = 2 * 1024 * 1024;
    public static final int MAX_ROWS = 10_000;
    public static final String ORIGIN = "SIMULEE";
    public static final List<String> HEADERS = List.of(
            "date", "evenementId", "reservationId", "equipementId", "categorie", "debut", "fin",
            "dureeHeures", "consommationSimuleeKwh", "seuilNormalKwh", "origine");

    public byte[] write(List<EnergyCsvRow> rows) {
        if (rows.size() > MAX_ROWS) {
            throw invalid("La journee depasse la limite de " + MAX_ROWS + " lignes.");
        }
        StringWriter output = new StringWriter();
        CSVFormat format = CSVFormat.RFC4180.builder().setHeader(HEADERS.toArray(String[]::new)).get();
        try (CSVPrinter printer = new CSVPrinter(output, format)) {
            for (EnergyCsvRow row : rows) {
                printer.printRecord(row.date(), row.evenementId(), row.reservationId(), row.equipementId(),
                        protectSpreadsheetCell(row.categorie()), row.debut(), row.fin(),
                        row.dureeHeures().toPlainString(), row.consommationSimuleeKwh().toPlainString(),
                        row.seuilNormalKwh().toPlainString(), ORIGIN);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Impossible de generer le CSV en memoire.", ex);
        }
        byte[] bytes = output.toString().getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_FILE_BYTES) {
            throw invalid("Le CSV genere depasse la limite de 2 Mo.");
        }
        return bytes;
    }

    public List<EnergyCsvRow> read(byte[] content) {
        if (content == null || content.length == 0) {
            throw invalid("Le fichier CSV est vide.");
        }
        if (content.length > MAX_FILE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Le fichier CSV doit faire au maximum 2 Mo.");
        }
        String text = decodeUtf8(content);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        CSVFormat format = CSVFormat.RFC4180.builder().setHeader().setSkipHeaderRecord(true)
                .setIgnoreEmptyLines(false).setAllowMissingColumnNames(false).get();
        List<EnergyCsvRow> rows = new ArrayList<>();
        Set<String> keys = new HashSet<>();
        try (CSVParser parser = format.parse(new StringReader(text))) {
            if (!HEADERS.equals(parser.getHeaderNames())) {
                throw invalid("En-tete CSV incorrect. Colonnes attendues : " + String.join(",", HEADERS));
            }
            for (CSVRecord record : parser) {
                if (rows.size() >= MAX_ROWS) {
                    throw invalid("Le fichier depasse la limite de " + MAX_ROWS + " lignes.");
                }
                if (!record.isConsistent() || record.size() != HEADERS.size()) {
                    throw invalid("Nombre de colonnes incorrect a la ligne " + (record.getRecordNumber() + 1) + ".");
                }
                EnergyCsvRow row = parseRow(record);
                if (!keys.add(row.key())) {
                    throw invalid("Equipement duplique pour la reservation " + row.reservationId()
                            + " : " + row.equipementId() + ".");
                }
                rows.add(row);
            }
        } catch (ApiException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw invalid("Fichier CSV mal forme : verifier les colonnes et les guillemets.");
        }
        return List.copyOf(rows);
    }

    private EnergyCsvRow parseRow(CSVRecord record) {
        long number = record.getRecordNumber() + 1;
        try {
            LocalDate date = LocalDate.parse(record.get("date"));
            LocalDateTime start = LocalDateTime.parse(record.get("debut"));
            LocalDateTime end = LocalDateTime.parse(record.get("fin"));
            BigDecimal hours = number(record.get("dureeHeures"), true);
            BigDecimal consumption = number(record.get("consommationSimuleeKwh"), false);
            BigDecimal threshold = number(record.get("seuilNormalKwh"), true);
            String category = restoreSpreadsheetCell(record.get("categorie"));
            if (category.isBlank() || category.length() > 100 || category.chars().anyMatch(Character::isISOControl)) {
                throw new IllegalArgumentException("Categorie invalide");
            }
            if (!end.isAfter(start) || !ORIGIN.equals(record.get("origine"))) {
                throw new IllegalArgumentException("Periode ou origine invalide");
            }
            return new EnergyCsvRow(date, identifier(record.get("evenementId")),
                    identifier(record.get("reservationId")), identifier(record.get("equipementId")),
                    category, start, end, hours, consumption, threshold, ORIGIN);
        } catch (RuntimeException ex) {
            throw invalid("Valeur invalide a la ligne " + number
                    + " : dates ISO, identifiants positifs, nombres decimaux (point, 6 decimales maximum),"
                    + " duree et seuil strictement positifs et origine SIMULEE attendus.");
        }
    }

    private BigDecimal number(String value, boolean positive) {
        if (!value.matches("[0-9]{1,12}(?:\\.[0-9]{1,6})?")) {
            throw new IllegalArgumentException("Nombre invalide");
        }
        BigDecimal number = new BigDecimal(value).setScale(6, RoundingMode.UNNECESSARY);
        if (positive && number.signum() <= 0) {
            throw new IllegalArgumentException("Nombre positif attendu");
        }
        return number;
    }

    private long identifier(String value) {
        if (!value.matches("[1-9][0-9]{0,18}")) {
            throw new IllegalArgumentException("Identifiant invalide");
        }
        return Long.parseLong(value);
    }

    private String decodeUtf8(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException ex) {
            throw invalid("Le fichier doit etre encode en UTF-8.");
        }
    }

    private String protectSpreadsheetCell(String value) {
        return startsWithFormula(value) || value.startsWith("'") ? "'" + value : value;
    }

    private String restoreSpreadsheetCell(String value) {
        if (value.startsWith("'") && value.length() > 1
                && (startsWithFormula(value.substring(1)) || value.charAt(1) == '\'')) {
            return value.substring(1);
        }
        return value;
    }

    private boolean startsWithFormula(String value) {
        return !value.isEmpty() && "=+-@\t\r\n".indexOf(value.charAt(0)) >= 0;
    }

    private ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
