package tn.esprit.campusfix.greencampus.service.impl;

import com.mongodb.MongoClientException;
import com.mongodb.MongoException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.esprit.campusfix.greencampus.client.CampusDataProvider;
import tn.esprit.campusfix.greencampus.client.CampusDataSnapshot;
import tn.esprit.campusfix.greencampus.client.dto.RemoteEvent;
import tn.esprit.campusfix.greencampus.client.dto.RemoteReservation;
import tn.esprit.campusfix.greencampus.client.dto.RemoteResource;
import tn.esprit.campusfix.greencampus.csv.EnergyCsvCodec;
import tn.esprit.campusfix.greencampus.csv.EnergyCsvRow;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.domain.ConsumptionLine;
import tn.esprit.campusfix.greencampus.domain.DailyReport;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;
import tn.esprit.campusfix.greencampus.domain.EquipmentProfile;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.repository.DailyReportRepository;
import tn.esprit.campusfix.greencampus.repository.EquipmentProfileRepository;
import tn.esprit.campusfix.greencampus.service.DailyCsvService;

@Service
public class DailyCsvServiceImpl implements DailyCsvService {
    private static final BigDecimal NANOS_PER_HOUR = new BigDecimal("3600000000000");
    private static final Comparator<EnergyCsvRow> ROW_ORDER = Comparator
            .comparing(EnergyCsvRow::reservationId).thenComparing(EnergyCsvRow::equipementId);
    private static final Comparator<ConsumptionLine> LINE_ORDER = Comparator
            .comparing(ConsumptionLine::reservationId).thenComparing(ConsumptionLine::equipementId);

    private final CampusDataProvider campus;
    private final EquipmentProfileRepository profiles;
    private final DailyReportRepository reports;
    private final DailyImportWriter writer;
    private final EnergyCsvCodec csv;
    private final Clock clock;

    public DailyCsvServiceImpl(CampusDataProvider campus, EquipmentProfileRepository profiles,
            DailyReportRepository reports, DailyImportWriter writer, EnergyCsvCodec csv, Clock clock) {
        this.campus = campus;
        this.profiles = profiles;
        this.reports = reports;
        this.writer = writer;
        this.csv = csv;
        this.clock = clock;
    }

    @Override
    public LocalDate resolveDate(LocalDate date) {
        LocalDate today = LocalDate.now(clock);
        LocalDate resolved = date == null ? today.minusDays(1) : date;
        if (!resolved.isBefore(today)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La date analysee doit etre anterieure a aujourd'hui.");
        }
        return resolved;
    }

    @Override
    public byte[] generate(LocalDate requestedDate) {
        LocalDate date = resolveDate(requestedDate);
        DailyReport existing = reports.findById(date.toString()).orElse(null);
        if (existing != null) {
            return csv.write(existing.getLignes().stream().map(line -> row(date, line)).sorted(ROW_ORDER).toList());
        }
        List<EnergyCsvRow> rows = expectedLines(date).stream().map(line -> row(date, line)).toList();
        return csv.write(rows);
    }

    @Override
    public DailyReport importCsv(LocalDate requestedDate, byte[] content, String subject) {
        LocalDate date = resolveDate(requestedDate);
        if (subject == null || subject.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Un utilisateur authentifie est requis pour importer le CSV.");
        }
        List<EnergyCsvRow> rows = csv.read(content).stream().sorted(ROW_ORDER).toList();
        if (rows.stream().anyMatch(row -> !date.equals(row.date()))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Toutes les lignes doivent appartenir a la date " + date + ".");
        }
        DailyReport existing = reports.findById(date.toString()).orElse(null);
        if (existing != null) {
            return identicalOrConflict(existing, rows);
        }

        Map<String, ConsumptionLine> expected = new LinkedHashMap<>();
        for (ConsumptionLine line : expectedLines(date)) {
            expected.put(key(line), line);
        }
        Set<String> received = new HashSet<>();
        List<ConsumptionLine> imported = new ArrayList<>();
        for (EnergyCsvRow actual : rows) {
            ConsumptionLine source = expected.get(actual.key());
            if (source == null || !sameBusinessData(actual, row(date, source))) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "La ligne reservation/equipement " + actual.key()
                                + " ne correspond pas aux donnees Event, Room & Resource et au profil configure.");
            }
            received.add(actual.key());
            imported.add(withConsumption(source, actual.consommationSimuleeKwh()));
        }
        if (!received.equals(expected.keySet())) {
            Set<String> missing = new TreeSet<>(expected.keySet());
            missing.removeAll(received);
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Le CSV doit couvrir toute la journee. Lignes manquantes : " + missing + ".");
        }

        DailyReport report = DailyReport.builder()
                .id(date.toString()).date(date).importeLe(clock.instant()).importePar(subject)
                .origineDonnees(EnergyCsvCodec.ORIGIN).lignes(List.copyOf(imported))
                .totalConsommationKwh(sum(imported.stream().map(ConsumptionLine::consommationSimuleeKwh).toList()))
                .totalSeuilKwh(sum(imported.stream().map(ConsumptionLine::seuilNormalKwh).toList()))
                .nbAlertes((int) imported.stream().filter(ConsumptionLine::depassement).count()).build();
        List<EcologicalAlert> alerts = imported.stream().filter(ConsumptionLine::depassement)
                .map(line -> alert(report, line)).toList();
        try {
            // All CSV and remote checks finish before the short multi-document transaction begins.
            return writer.insert(report, alerts);
        } catch (RuntimeException ex) {
            if (!(ex instanceof DuplicateKeyException) && !isTransientTransactionConflict(ex)) {
                throw ex;
            }
            // A competing import may have committed the same day while this file was validated.
            DailyReport concurrent = reports.findById(date.toString()).orElseThrow(() ->
                    new ApiException(HttpStatus.CONFLICT,
                            "Une importation concurrente est en cours pour cette date ; veuillez reessayer."));
            return identicalOrConflict(concurrent, rows);
        }
    }

    private List<ConsumptionLine> expectedLines(LocalDate date) {
        CampusDataSnapshot snapshot = campus.load();
        if (snapshot == null || snapshot.events() == null || snapshot.reservations() == null) {
            throw sourceError("Reponse incomplete des services du campus.");
        }
        Map<Long, RemoteEvent> events = indexEvents(snapshot.events());
        Map<String, EquipmentProfile> profilesByCategory = new HashMap<>();
        for (EquipmentProfile profile : profiles.findAll()) {
            profilesByCategory.put(category(profile.getCategorie()), profile);
        }
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
        Set<Long> reservationIds = new HashSet<>();
        Set<String> missingCategories = new TreeSet<>();
        Set<Long> missingEquipment = new TreeSet<>();
        List<ConsumptionLine> lines = new ArrayList<>();
        for (RemoteReservation reservation : snapshot.reservations()) {
            if (reservation == null || reservation.id() == null || reservation.id() <= 0
                    || !reservationIds.add(reservation.id())) {
                throw sourceError("Reservation absente, sans identifiant ou dupliquee dans Room & Resource.");
            }
            if (!"CONFIRMEE".equals(reservation.statut()) || reservation.eventId() == null) {
                continue;
            }
            requireInterval(reservation.dateDebut(), reservation.dateFin(), "reservation " + reservation.id());
            if (!reservation.dateDebut().isBefore(dayEnd) || !reservation.dateFin().isAfter(dayStart)) {
                continue;
            }
            RemoteEvent event = events.get(reservation.eventId());
            if (event == null) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Evenement " + reservation.eventId()
                        + " introuvable pour la reservation " + reservation.id() + ".");
            }
            if (!"PUBLIE".equals(event.statut()) && !"TERMINE".equals(event.statut())) {
                continue;
            }
            requireInterval(event.dateDebut(), event.dateFin(), "evenement " + event.id());
            LocalDateTime start = max(dayStart, max(reservation.dateDebut(), event.dateDebut()));
            LocalDateTime end = min(dayEnd, min(reservation.dateFin(), event.dateFin()));
            if (!start.isBefore(end)) {
                continue;
            }
            List<RemoteResource> resources = reservation.ressources();
            if (resources == null) {
                throw sourceError("Ressources absentes pour la reservation " + reservation.id() + ".");
            }
            Set<Long> resourceIds = new HashSet<>();
            for (RemoteResource resource : resources) {
                if (resource == null || resource.id() == null || resource.id() <= 0 || !resourceIds.add(resource.id())) {
                    throw sourceError("Ressource absente ou dupliquee dans la reservation " + reservation.id() + ".");
                }
            }
            List<Long> rooms = resources.stream().filter(resource -> "SALLE".equals(resource.type()))
                    .map(RemoteResource::id).sorted().toList();
            List<RemoteResource> equipment = resources.stream()
                    .filter(resource -> "EQUIPEMENT".equals(resource.type())).toList();
            if (equipment.isEmpty()) {
                missingEquipment.add(reservation.id());
            }
            for (RemoteResource resource : equipment) {
                String equipmentCategory = category(resource.categorie());
                EquipmentProfile profile = profilesByCategory.get(equipmentCategory);
                if (profile == null || profile.getSeuilNormalKwhParHeure() == null
                        || profile.getSeuilNormalKwhParHeure().signum() <= 0) {
                    missingCategories.add(equipmentCategory.isEmpty() ? "(categorie vide)" : equipmentCategory);
                    continue;
                }
                BigDecimal preciseHours = BigDecimal.valueOf(Duration.between(start, end).toNanos())
                        .divide(NANOS_PER_HOUR, 12, RoundingMode.HALF_UP);
                BigDecimal hours = scale(preciseHours);
                BigDecimal threshold = scale(profile.getSeuilNormalKwhParHeure().multiply(preciseHours));
                if (hours.signum() <= 0 || threshold.signum() <= 0) {
                    throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                            "Duree ou seuil trop petit pour la precision de 6 decimales : reservation " + reservation.id() + ".");
                }
                lines.add(new ConsumptionLine(event.id(), event.titre(), reservation.id(), resource.id(),
                        resource.nom(), equipmentCategory, rooms, start, end, hours,
                        simulate(date, reservation.id(), resource.id(), threshold), threshold));
                if (lines.size() > EnergyCsvCodec.MAX_ROWS) {
                    throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "La journee depasse 10000 lignes.");
                }
            }
        }
        if (!missingEquipment.isEmpty() || !missingCategories.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Analyse incomplete. Reservations sans equipement explicitement reserve : " + missingEquipment
                            + ". Categories sans profil valide : " + missingCategories + ".");
        }
        validateNoOverlap(lines);
        return lines.stream().sorted(LINE_ORDER).toList();
    }

    private Map<Long, RemoteEvent> indexEvents(List<RemoteEvent> events) {
        Map<Long, RemoteEvent> indexed = new HashMap<>();
        for (RemoteEvent event : events) {
            if (event == null || event.id() == null || event.id() <= 0 || indexed.put(event.id(), event) != null) {
                throw sourceError("Evenement absent, sans identifiant ou duplique dans Event.");
            }
        }
        return indexed;
    }

    private void validateNoOverlap(List<ConsumptionLine> lines) {
        Map<Long, List<ConsumptionLine>> byEquipment = new HashMap<>();
        for (ConsumptionLine line : lines) {
            byEquipment.computeIfAbsent(line.equipementId(), unused -> new ArrayList<>()).add(line);
        }
        for (var entry : byEquipment.entrySet()) {
            List<ConsumptionLine> uses = entry.getValue().stream().sorted(Comparator.comparing(ConsumptionLine::debut)).toList();
            for (int i = 1; i < uses.size(); i++) {
                if (uses.get(i).debut().isBefore(uses.get(i - 1).fin())) {
                    throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Chevauchement de reservations pour l'equipement "
                            + entry.getKey() + " : " + uses.get(i - 1).reservationId() + " et " + uses.get(i).reservationId() + ".");
                }
            }
        }
    }

    private BigDecimal simulate(LocalDate date, Long reservationId, Long equipmentId, BigDecimal threshold) {
        int seed = Objects.hash(date.toEpochDay(), reservationId, equipmentId);
        // Stable demo readings: most are below the limit, some deliberately exceed it.
        int percent = Math.floorMod(seed, 10) < 2 ? 110 + Math.floorMod(seed, 31) : 70 + Math.floorMod(seed, 30);
        return scale(threshold.multiply(BigDecimal.valueOf(percent, 2)));
    }

    private DailyReport identicalOrConflict(DailyReport existing, List<EnergyCsvRow> received) {
        List<EnergyCsvRow> stored = existing.getLignes().stream().map(line -> row(existing.getDate(), line))
                .sorted(ROW_ORDER).toList();
        if (!stored.equals(received)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Un bilan different existe deja pour cette journee. L'historique et ses alertes sont conserves.");
        }
        return existing;
    }

    private boolean sameBusinessData(EnergyCsvRow actual, EnergyCsvRow expected) {
        return new EnergyCsvRow(actual.date(), actual.evenementId(), actual.reservationId(), actual.equipementId(),
                actual.categorie(), actual.debut(), actual.fin(), actual.dureeHeures(),
                expected.consommationSimuleeKwh(), actual.seuilNormalKwh(), actual.origine()).equals(expected);
    }

    private ConsumptionLine withConsumption(ConsumptionLine line, BigDecimal consumption) {
        return new ConsumptionLine(line.evenementId(), line.evenementTitre(), line.reservationId(), line.equipementId(),
                line.equipementNom(), line.categorie(), line.salleIds(), line.debut(), line.fin(), line.dureeHeures(),
                consumption, line.seuilNormalKwh());
    }

    private EnergyCsvRow row(LocalDate date, ConsumptionLine line) {
        return new EnergyCsvRow(date, line.evenementId(), line.reservationId(), line.equipementId(), line.categorie(),
                line.debut(), line.fin(), scale(line.dureeHeures()), scale(line.consommationSimuleeKwh()),
                scale(line.seuilNormalKwh()), EnergyCsvCodec.ORIGIN);
    }

    private EcologicalAlert alert(DailyReport report, ConsumptionLine line) {
        return EcologicalAlert.builder().id(report.getId() + ":" + key(line)).bilanId(report.getId())
                .date(report.getDate()).evenementId(line.evenementId()).reservationId(line.reservationId())
                .equipementId(line.equipementId()).equipementNom(line.equipementNom())
                .consommationSimuleeKwh(line.consommationSimuleeKwh()).seuilNormalKwh(line.seuilNormalKwh())
                .depassementKwh(line.consommationSimuleeKwh().subtract(line.seuilNormalKwh()))
                .statut(AlertStatus.OUVERTE).creeLe(report.getImporteLe()).build();
    }

    private BigDecimal sum(List<BigDecimal> values) {
        return scale(values.stream().reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(6, RoundingMode.HALF_UP);
    }

    private String key(ConsumptionLine line) {
        return line.reservationId() + ":" + line.equipementId();
    }

    private String category(String value) {
        String normalized = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (normalized.isBlank() || normalized.length() > 100 || normalized.chars().anyMatch(Character::isISOControl)) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Une categorie source est invalide : valeur obligatoire, maximum 100 caracteres normalises, sans caracteres de controle.");
        }
        return normalized;
    }

    private void requireInterval(LocalDateTime start, LocalDateTime end, String owner) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw sourceError("Periode invalide pour " + owner + ".");
        }
    }

    private LocalDateTime min(LocalDateTime left, LocalDateTime right) {
        return left.isBefore(right) ? left : right;
    }

    private LocalDateTime max(LocalDateTime left, LocalDateTime right) {
        return left.isAfter(right) ? left : right;
    }

    private ApiException sourceError(String message) {
        return new ApiException(HttpStatus.BAD_GATEWAY, message);
    }

    private boolean isTransientTransactionConflict(Throwable exception) {
        Set<Throwable> causes = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        boolean transactionConflict = false;
        for (Throwable cause = exception; cause != null && causes.add(cause); cause = cause.getCause()) {
            // A lost MongoDB connection is an availability error, even if the transaction also has a transient label.
            if (cause instanceof MongoClientException) {
                return false;
            }
            if (cause instanceof MongoException mongo
                    && (mongo.getCode() == 112 || mongo.hasErrorLabel("TransientTransactionError"))) {
                transactionConflict = true;
            }
        }
        return transactionConflict;
    }
}
