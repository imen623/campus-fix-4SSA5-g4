import com.mongodb.ReadConcern;
import com.mongodb.TransactionOptions;
import com.mongodb.WriteConcern;
import com.mongodb.client.ClientSession;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.bson.json.JsonMode;
import org.bson.json.JsonWriterSettings;
import org.bson.types.Decimal128;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

import static com.mongodb.client.model.Filters.eq;

/** Local data correction: prepare a BSON-preserving backup, then apply one transaction. */
public class NormalizeGreenCampusData {
    private static final String DATABASE = "campusfix_greencampus";
    private static final String ORIGINAL_BATCH = "greencampus-simulation-20261221-20270104-v1";
    private static final String NEW_BATCH = "greencampus-local-20261222-20261229-v2";
    private static final String REPORTS = "bilans_journaliers";
    private static final String ALERTS = "alertes_ecologiques";
    private static final String PROFILES = "profils_equipements";
    private static final LocalDate FIRST = LocalDate.of(2026, 12, 22);
    private static final LocalDate LAST = LocalDate.of(2026, 12, 29);
    private static final ZoneId ZONE = ZoneId.of("Africa/Tunis");
    private static final JsonWriterSettings JSON = JsonWriterSettings.builder().outputMode(JsonMode.EXTENDED).build();
    private static final TransactionOptions TX = TransactionOptions.builder()
        .readConcern(ReadConcern.SNAPSHOT).writeConcern(WriteConcern.MAJORITY).build();

    public static void main(String[] args) throws Exception {
        if (args.length != 2 || !Set.of("prepare", "apply").contains(args[0])) {
            throw new IllegalArgumentException("Usage: NormalizeGreenCampusData.java prepare|apply <backup-directory>");
        }
        Path directory = Path.of(args[1]).toAbsolutePath().normalize();
        try (var client = MongoClients.create("mongodb://127.0.0.1:27017/?directConnection=true&serverSelectionTimeoutMS=5000")) {
            var db = client.getDatabase(DATABASE);
            var hello = db.runCommand(new Document("hello", 1));
            require("rs0".equals(hello.getString("setName")), "Local replica set rs0 is required.");
            if (args[0].equals("prepare")) prepare(client, db, directory);
            else apply(client, db, directory);
        }
    }

    private static void prepare(MongoClient client, MongoDatabase db, Path directory) throws Exception {
        require(!Files.exists(directory), "Backup directory already exists.");
        Map<String, List<Document>> snapshot;
        try (var session = client.startSession()) {
            snapshot = session.withTransaction(() -> {
                Map<String, List<Document>> result = new LinkedHashMap<>();
                for (String collection : List.of(REPORTS, ALERTS, PROFILES)) result.put(collection, read(db, session, collection));
                return result;
            }, TX);
        }
        require(!snapshot.get(REPORTS).isEmpty(), "No source daily reports found.");
        require(snapshot.get(REPORTS).stream().allMatch(doc -> ORIGINAL_BATCH.equals(doc.getString("_seedBatch"))),
            "Reports contain data outside the expected simulation batch.");
        require(snapshot.get(ALERTS).stream().allMatch(doc -> ORIGINAL_BATCH.equals(doc.getString("_seedBatch"))),
            "Alerts contain data outside the expected simulation batch.");

        Files.createDirectories(directory);
        for (var entry : snapshot.entrySet()) write(directory.resolve(entry.getKey() + ".before.jsonl"), entry.getValue());

        List<Document> kept = snapshot.get(REPORTS).stream().filter(doc -> {
            LocalDate day = LocalDate.parse(doc.getString("_id"));
            return !day.isBefore(FIRST) && !day.isAfter(LAST);
        }).toList();
        require(kept.size() == 8, "All eight source dates from December 22 through 29 must exist.");

        TreeSet<Long> oldEvents = new TreeSet<>(), oldReservations = new TreeSet<>(), oldResources = new TreeSet<>();
        for (Document report : kept) for (Document line : lines(report)) {
            oldEvents.add(number(line, "evenementId"));
            oldReservations.add(number(line, "reservationId"));
            oldResources.add(number(line, "equipementId"));
            for (Number room : line.getList("salleIds", Number.class, List.of())) oldResources.add(room.longValue());
        }
        Map<Long, Long> eventIds = renumber(oldEvents), reservationIds = renumber(oldReservations), resourceIds = renumber(oldResources);
        List<Document> newReports = new ArrayList<>(), newAlerts = new ArrayList<>();
        for (Document source : kept) {
            Document report = clone(source);
            LocalDate day = LocalDate.parse(report.getString("_id"));
            List<Document> newLines = new ArrayList<>();
            for (int index = 0; index < lines(source).size(); index++) {
                Document line = clone(lines(source).get(index));
                line.put("evenementId", eventIds.get(number(line, "evenementId")));
                line.put("reservationId", reservationIds.get(number(line, "reservationId")));
                line.put("equipementId", resourceIds.get(number(line, "equipementId")));
                line.put("salleIds", line.getList("salleIds", Number.class, List.of()).stream()
                    .map(room -> resourceIds.get(room.longValue())).toList());
                BigDecimal ratio = new BigDecimal("0.68").add(new BigDecimal("0.025")
                    .multiply(BigDecimal.valueOf((day.getDayOfMonth() + index) % 9)));
                if (day.equals(LocalDate.of(2026, 12, 24)) && index == 2) ratio = new BigDecimal("1.15");
                if (day.equals(LocalDate.of(2026, 12, 27)) && index == 0) ratio = new BigDecimal("1.20");
                if (day.equals(LocalDate.of(2026, 12, 27)) && index == 5) ratio = new BigDecimal("1.10");
                line.put("consommationSimuleeKwh", bson(decimal(line, "seuilNormalKwh").multiply(ratio)));
                newLines.add(line);
            }
            Date lastReading = newLines.stream().map(line -> line.getDate("fin")).max(Date::compareTo).orElseThrow();
            Date imported = Date.from(lastReading.toInstant().plusSeconds(1800));
            report.put("_seedBatch", NEW_BATCH);
            report.put("importeLe", imported);
            report.put("importePar", "simulation-locale");
            report.put("lignes", newLines);
            report.put("totalConsommationKwh", bson(sum(newLines, "consommationSimuleeKwh")));
            report.put("totalSeuilKwh", bson(sum(newLines, "seuilNormalKwh")));
            report.put("nbAlertes", (int) newLines.stream().filter(NormalizeGreenCampusData::exceeds).count());
            newReports.add(report);
            for (int index = 0; index < newLines.size(); index++) {
                Document line = newLines.get(index);
                if (!exceeds(line)) continue;
                boolean treated = day.getDayOfMonth() == 24 || index == 5;
                Document alert = new Document("_id", alertId(report, line))
                    .append("_class", "tn.esprit.campusfix.greencampus.domain.EcologicalAlert")
                    .append("_seedBatch", NEW_BATCH).append("bilanId", report.getString("_id"))
                    .append("date", report.getDate("date")).append("evenementId", line.get("evenementId"))
                    .append("reservationId", line.get("reservationId")).append("equipementId", line.get("equipementId"))
                    .append("equipementNom", line.getString("equipementNom"))
                    .append("consommationSimuleeKwh", line.get("consommationSimuleeKwh"))
                    .append("seuilNormalKwh", line.get("seuilNormalKwh"))
                    .append("depassementKwh", bson(decimal(line, "consommationSimuleeKwh").subtract(decimal(line, "seuilNormalKwh"))))
                    .append("statut", treated ? "TRAITEE" : "OUVERTE")
                    .append("commentaire", treated ? "Exemple de traitement : verification de l'arret de l'equipement." : null)
                    .append("creeLe", imported)
                    .append("traiteeLe", treated ? Date.from(day.plusDays(1).atTime(9, 0).atZone(ZONE).toInstant()) : null)
                    .append("traiteePar", treated ? "simulation-locale" : null);
                newAlerts.add(alert);
            }
        }
        newReports.sort(Comparator.comparing(doc -> doc.getString("_id")));
        newAlerts.sort(Comparator.comparing(doc -> doc.getString("_id")));
        validate(newReports, newAlerts, snapshot.get(PROFILES));
        write(directory.resolve(REPORTS + ".after.jsonl"), newReports);
        write(directory.resolve(ALERTS + ".after.jsonl"), newAlerts);
        Document mapping = new Document("evenements", mapping(eventIds)).append("reservations", mapping(reservationIds))
            .append("ressources", mapping(resourceIds));
        write(directory.resolve("id-mapping.jsonl"), List.of(mapping));
        write(directory.resolve("manifest.jsonl"), List.of(new Document("database", DATABASE)
            .append("dateDebut", FIRST.toString()).append("dateFin", LAST.toString())
            .append("bilansAvant", snapshot.get(REPORTS).size()).append("alertesAvant", snapshot.get(ALERTS).size())
            .append("bilansApres", newReports.size()).append("alertesApres", newAlerts.size())));
        System.out.println("Backup and reviewed data plan: " + directory);
        printSummary(newReports, newAlerts);
    }

    private static void apply(MongoClient client, MongoDatabase db, Path directory) throws Exception {
        var beforeReports = load(directory.resolve(REPORTS + ".before.jsonl"));
        var beforeAlerts = load(directory.resolve(ALERTS + ".before.jsonl"));
        var profiles = load(directory.resolve(PROFILES + ".before.jsonl"));
        var reports = load(directory.resolve(REPORTS + ".after.jsonl"));
        var alerts = load(directory.resolve(ALERTS + ".after.jsonl"));
        validate(reports, alerts, profiles);
        try (var session = client.startSession()) {
            session.withTransaction(() -> {
                require(read(db, session, REPORTS).equals(beforeReports), "Reports changed since backup; prepare a fresh plan.");
                require(read(db, session, ALERTS).equals(beforeAlerts), "Alerts changed since backup; prepare a fresh plan.");
                require(read(db, session, PROFILES).equals(profiles), "Equipment profiles changed since backup.");
                db.getCollection(ALERTS).deleteMany(session, eq("_seedBatch", ORIGINAL_BATCH));
                db.getCollection(REPORTS).deleteMany(session, eq("_seedBatch", ORIGINAL_BATCH));
                db.getCollection(REPORTS).insertMany(session, reports);
                db.getCollection(ALERTS).insertMany(session, alerts);
                validate(read(db, session, REPORTS), read(db, session, ALERTS), read(db, session, PROFILES));
                return true;
            }, TX);
        }
        System.out.println("MongoDB transaction committed.");
        printSummary(reports, alerts);
    }

    private static void validate(List<Document> reports, List<Document> alerts, List<Document> profiles) {
        require(reports.size() == 8, "Exactly eight daily reports are required.");
        Map<String, BigDecimal> rates = new HashMap<>();
        for (Document profile : profiles) rates.put(profile.getString("categorie"), decimal(profile, "seuilNormalKwhParHeure"));
        Map<String, Document> alertById = new HashMap<>();
        for (Document alert : alerts) require(alertById.put(alert.getString("_id"), alert) == null, "Duplicate alert.");
        Set<String> matchedAlerts = new HashSet<>(), reportDates = new HashSet<>();
        int normalDays = 0;
        for (Document report : reports) {
            LocalDate day = LocalDate.parse(report.getString("_id"));
            require(!day.isBefore(FIRST) && !day.isAfter(LAST), "Report date outside the requested window.");
            require(reportDates.add(day.toString()), "Duplicate daily report.");
            require(day.equals(report.getDate("date").toInstant().atZone(ZONE).toLocalDate()), "Report date and ID differ.");
            require("SIMULEE".equals(report.getString("origineDonnees")), "Simulation origin must be preserved.");
            Set<String> keys = new HashSet<>();
            int breaches = 0;
            for (Document line : lines(report)) {
                long event = number(line, "evenementId"), reservation = number(line, "reservationId"), equipment = number(line, "equipementId");
                require(event > 0 && event <= 24 && reservation > 0 && reservation <= 24 && equipment > 0 && equipment <= 8,
                    "External identifiers must be small positive values.");
                require(keys.add(reservation + ":" + equipment), "Duplicate reservation/equipment line.");
                for (Number room : line.getList("salleIds", Number.class, List.of())) require(room.longValue() > 0 && room.longValue() <= 8, "Invalid room identifier.");
                var start = line.getDate("debut").toInstant().atZone(ZONE);
                var end = line.getDate("fin").toInstant().atZone(ZONE);
                require(day.equals(start.toLocalDate()) && day.equals(end.toLocalDate()) && start.isBefore(end), "A reading must remain within its day.");
                BigDecimal hours = BigDecimal.valueOf(java.time.Duration.between(start, end).toSeconds())
                    .divide(BigDecimal.valueOf(3600), 6, RoundingMode.HALF_UP);
                require(hours.compareTo(decimal(line, "dureeHeures")) == 0, "Reading duration is inconsistent.");
                BigDecimal rate = rates.get(line.getString("categorie"));
                require(rate != null && bson(rate.multiply(hours)).bigDecimalValue().compareTo(decimal(line, "seuilNormalKwh")) == 0,
                    "Threshold does not match the equipment profile.");
                require(decimal(line, "consommationSimuleeKwh").signum() >= 0, "Consumption cannot be negative.");
                require(!report.getDate("importeLe").before(line.getDate("fin")), "Report import precedes its readings.");
                if (!exceeds(line)) continue;
                breaches++;
                String id = alertId(report, line);
                Document alert = alertById.get(id);
                require(alert != null && matchedAlerts.add(id), "Missing or duplicate alert for a threshold breach.");
                require(day.toString().equals(alert.getString("bilanId")) && report.getDate("date").equals(alert.getDate("date")), "Alert/report link is invalid.");
                for (String key : List.of("evenementId", "reservationId", "equipementId", "consommationSimuleeKwh", "seuilNormalKwh"))
                    require(Objects.equals(line.get(key), alert.get(key)), "Alert fields differ from the reading: " + key);
                require(decimal(alert, "depassementKwh").compareTo(decimal(line, "consommationSimuleeKwh").subtract(decimal(line, "seuilNormalKwh"))) == 0,
                    "Alert excess is inconsistent.");
                boolean treated = "TRAITEE".equals(alert.getString("statut"));
                require(treated || "OUVERTE".equals(alert.getString("statut")), "Unknown alert state.");
                require(treated == (alert.getDate("traiteeLe") != null && alert.getString("traiteePar") != null), "Treatment metadata is inconsistent.");
                if (treated) require(!alert.getDate("traiteeLe").before(alert.getDate("creeLe")), "Treatment precedes alert creation.");
            }
            require(breaches == report.getInteger("nbAlertes"), "Report alert count is inconsistent.");
            require(sum(lines(report), "consommationSimuleeKwh").compareTo(decimal(report, "totalConsommationKwh")) == 0, "Consumption total is inconsistent.");
            require(sum(lines(report), "seuilNormalKwh").compareTo(decimal(report, "totalSeuilKwh")) == 0, "Threshold total is inconsistent.");
            if (breaches == 0) normalDays++;
        }
        require(normalDays == 6 && matchedAlerts.size() == alerts.size() && alerts.size() == 3,
            "The reviewed dataset must contain six normal days and three alerts across two days.");
    }

    private static void printSummary(List<Document> reports, List<Document> alerts) {
        for (Document report : reports) System.out.println(report.getString("_id") + " | readings=" + lines(report).size()
            + " | consumption=" + decimal(report, "totalConsommationKwh") + " | threshold=" + decimal(report, "totalSeuilKwh")
            + " | alerts=" + report.getInteger("nbAlertes"));
        System.out.println("Alert states: open=" + alerts.stream().filter(a -> "OUVERTE".equals(a.getString("statut"))).count()
            + ", treated=" + alerts.stream().filter(a -> "TRAITEE".equals(a.getString("statut"))).count());
    }

    private static List<Document> read(MongoDatabase db, ClientSession session, String collection) {
        return db.getCollection(collection).find(session).sort(new Document("_id", 1)).into(new ArrayList<>());
    }
    private static List<Document> lines(Document report) { return report.getList("lignes", Document.class, List.of()); }
    private static long number(Document doc, String key) { return ((Number) doc.get(key)).longValue(); }
    private static Document clone(Document doc) { return Document.parse(doc.toJson(JSON)); }
    private static BigDecimal decimal(Document doc, String key) { return ((Decimal128) doc.get(key)).bigDecimalValue(); }
    private static Decimal128 bson(BigDecimal value) { return new Decimal128(value.setScale(6, RoundingMode.HALF_UP)); }
    private static BigDecimal sum(List<Document> lines, String key) {
        return lines.stream().map(line -> decimal(line, key)).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(6, RoundingMode.HALF_UP);
    }
    private static boolean exceeds(Document line) { return decimal(line, "consommationSimuleeKwh").compareTo(decimal(line, "seuilNormalKwh")) > 0; }
    private static String alertId(Document report, Document line) { return report.getString("_id") + ":" + number(line, "reservationId") + ":" + number(line, "equipementId"); }
    private static Map<Long, Long> renumber(SortedSet<Long> values) {
        Map<Long, Long> result = new LinkedHashMap<>();
        for (Long old : values) result.put(old, (long) result.size() + 1);
        return result;
    }
    private static List<Document> mapping(Map<Long, Long> values) {
        return values.entrySet().stream().map(entry -> new Document("ancien", entry.getKey()).append("nouveau", entry.getValue())).toList();
    }
    private static List<Document> load(Path file) throws Exception {
        return Files.readAllLines(file, StandardCharsets.UTF_8).stream().filter(line -> !line.isBlank()).map(Document::parse).toList();
    }
    private static void write(Path file, List<Document> documents) throws Exception {
        Files.write(file, documents.stream().map(doc -> doc.toJson(JSON)).toList(), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
    }
    private static void require(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
}
