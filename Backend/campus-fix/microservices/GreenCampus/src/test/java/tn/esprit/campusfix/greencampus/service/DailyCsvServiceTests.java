package tn.esprit.campusfix.greencampus.service;

import com.mongodb.MongoException;
import com.mongodb.MongoTimeoutException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import tn.esprit.campusfix.greencampus.client.CampusDataProvider;
import tn.esprit.campusfix.greencampus.client.CampusDataSnapshot;
import tn.esprit.campusfix.greencampus.client.dto.RemoteEvent;
import tn.esprit.campusfix.greencampus.client.dto.RemoteReservation;
import tn.esprit.campusfix.greencampus.client.dto.RemoteResource;
import tn.esprit.campusfix.greencampus.csv.EnergyCsvCodec;
import tn.esprit.campusfix.greencampus.csv.EnergyCsvRow;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.domain.DailyReport;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;
import tn.esprit.campusfix.greencampus.domain.EquipmentProfile;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.repository.DailyReportRepository;
import tn.esprit.campusfix.greencampus.repository.EquipmentProfileRepository;
import tn.esprit.campusfix.greencampus.service.impl.DailyCsvServiceImpl;
import tn.esprit.campusfix.greencampus.service.impl.DailyImportWriter;

@ExtendWith(MockitoExtension.class)
class DailyCsvServiceTests {
    @Mock CampusDataProvider campus;
    @Mock EquipmentProfileRepository profiles;
    @Mock DailyReportRepository reports;
    @Mock DailyImportWriter writer;

    private final LocalDate day = LocalDate.of(2026, 12, 20);
    private final EnergyCsvCodec codec = new EnergyCsvCodec();
    private DailyCsvService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-20T23:30:00Z"), ZoneId.of("Africa/Tunis"));
        service = new DailyCsvServiceImpl(campus, profiles, reports, writer, codec, clock);
    }

    @Test
    void defaultsToYesterdayInTunisAndRejectsTodayAndFutureDates() {
        assertThat(service.resolveDate(null)).isEqualTo(day);
        assertFailure(HttpStatus.BAD_REQUEST, () -> service.generate(day.plusDays(1)));
        assertFailure(HttpStatus.BAD_REQUEST, () -> service.generate(day.plusDays(2)));
        verifyNoInteractions(campus, profiles, reports, writer);
    }

    @Test
    void combinesMultipleEventsAndKeepsRepeatedEquipmentInSeparateNonOverlappingReservations() {
        RemoteEvent first = event(1, day.atTime(8, 0), day.atTime(12, 0), "TERMINE");
        RemoteEvent second = event(2, day.atTime(14, 0), day.atTime(16, 0), "PUBLIE");
        data(List.of(first, second), List.of(reservation(10, first, first.dateDebut(), first.dateFin(), equipment(100)),
                reservation(11, second, second.dateDebut(), second.dateFin(), equipment(100), equipment(101))));

        byte[] exported = service.generate(null);
        List<EnergyCsvRow> rows = codec.read(exported);

        assertThat(rows).hasSize(3);
        assertThat(rows).extracting(EnergyCsvRow::evenementId).containsExactly(1L, 2L, 2L);
        assertThat(rows.get(0).seuilNormalKwh()).isEqualByComparingTo("2");
        assertThat(rows.get(1).seuilNormalKwh()).isEqualByComparingTo("1");
        assertThat(rows).allMatch(row -> "SIMULEE".equals(row.origine()));
        assertThat(service.generate(day)).isEqualTo(exported);
        verifyNoInteractions(writer);
    }

    @Test
    void clipsReservationsToBothEventTimesAndTheRequestedCalendarDay() {
        RemoteEvent event = event(1, day.atTime(1, 0), day.plusDays(1).atTime(3, 0), "PUBLIE");
        data(List.of(event), List.of(reservation(10, event, day.minusDays(1).atTime(23, 0),
                day.plusDays(1).atTime(1, 0), equipment(100))));

        EnergyCsvRow row = codec.read(service.generate(day)).get(0);

        assertThat(row.debut()).isEqualTo(day.atTime(1, 0));
        assertThat(row.fin()).isEqualTo(day.plusDays(1).atStartOfDay());
        assertThat(row.dureeHeures()).isEqualByComparingTo("23");
        assertThat(row.seuilNormalKwh()).isEqualByComparingTo("11.5");
    }

    @Test
    void ignoresCancelledDraftAndReservationsOutsideTheHalfOpenDay() {
        RemoteEvent cancelled = event(1, day.atTime(8, 0), day.atTime(10, 0), "ANNULE");
        RemoteEvent draft = event(2, day.atTime(11, 0), day.atTime(12, 0), "BROUILLON");
        RemoteEvent tomorrow = event(3, day.plusDays(1).atStartOfDay(), day.plusDays(1).atTime(1, 0), "PUBLIE");
        data(List.of(cancelled, draft, tomorrow), List.of(
                reservation(10, cancelled, cancelled.dateDebut(), cancelled.dateFin(), equipment(100)),
                reservation(11, draft, draft.dateDebut(), draft.dateFin(), equipment(100)),
                reservation(12, tomorrow, tomorrow.dateDebut(), tomorrow.dateFin(), equipment(100))));

        assertThat(codec.read(service.generate(day))).isEmpty();
    }

    @Test
    void refusesMissingEquipmentAndMissingCategoryProfilesRatherThanInventingConsumption() {
        RemoteEvent event = event(1, day.atTime(8, 0), day.atTime(12, 0), "TERMINE");
        data(List.of(event), List.of(reservation(10, event, event.dateDebut(), event.dateFin())));

        assertThatThrownBy(() -> service.generate(day)).isInstanceOfSatisfying(ApiException.class, exception -> {
            assertThat(exception.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
            assertThat(exception.getMessage()).contains("[10]");
        });

        when(campus.load()).thenReturn(new CampusDataSnapshot(List.of(event),
                List.of(reservation(10, event, event.dateDebut(), event.dateFin(), equipment(100)))));
        when(profiles.findAll()).thenReturn(List.of());
        assertThatThrownBy(() -> service.generate(day)).isInstanceOfSatisfying(ApiException.class, exception -> {
            assertThat(exception.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
            assertThat(exception.getMessage()).contains("ORDINATEUR");
        });
    }

    @Test
    void refusesOverlappingBookingsOfTheSamePhysicalEquipment() {
        RemoteEvent first = event(1, day.atTime(8, 0), day.atTime(12, 0), "TERMINE");
        RemoteEvent second = event(2, day.atTime(11, 0), day.atTime(14, 0), "TERMINE");
        data(List.of(first, second), List.of(reservation(10, first, first.dateDebut(), first.dateFin(), equipment(100)),
                reservation(11, second, second.dateDebut(), second.dateFin(), equipment(100))));

        assertThatThrownBy(() -> service.generate(day)).isInstanceOfSatisfying(ApiException.class, exception -> {
            assertThat(exception.getStatus()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
            assertThat(exception.getMessage()).contains("Chevauchement", "100");
        });
    }

    @Test
    void importsTheCompleteDayAndCreatesAlertsOnlyForStrictExceedances() {
        arrangeOneEventTwoEquipment();
        List<EnergyCsvRow> generated = codec.read(service.generate(day));
        EnergyCsvRow excessive = consumption(generated.get(0), "3");
        EnergyCsvRow equalToThreshold = consumption(generated.get(1), "2");
        when(writer.insert(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        DailyReport imported = service.importCsv(day, codec.write(List.of(equalToThreshold, excessive)), "admin-subject");

        assertThat(imported.getOrigineDonnees()).isEqualTo("SIMULEE");
        assertThat(imported.getImportePar()).isEqualTo("admin-subject");
        assertThat(imported.getTotalConsommationKwh()).isEqualByComparingTo("5");
        assertThat(imported.getTotalSeuilKwh()).isEqualByComparingTo("4");
        assertThat(imported.getNbAlertes()).isEqualTo(1);
        assertThat(imported.getLignes().get(0).salleIds()).containsExactly(500L);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EcologicalAlert>> alerts = ArgumentCaptor.forClass(List.class);
        verify(writer).insert(any(), alerts.capture());
        assertThat(alerts.getValue()).singleElement().satisfies(alert -> {
            assertThat(alert.getId()).isEqualTo(day + ":10:100");
            assertThat(alert.getDepassementKwh()).isEqualByComparingTo("1");
            assertThat(alert.getStatut()).isEqualTo(AlertStatus.OUVERTE);
        });
    }

    @Test
    void refusesTamperedThresholdsAndMissingRowsBeforeAnyWrite() {
        arrangeOneEventTwoEquipment();
        List<EnergyCsvRow> generated = codec.read(service.generate(day));
        EnergyCsvRow first = generated.get(0);
        EnergyCsvRow forged = new EnergyCsvRow(first.date(), first.evenementId(), first.reservationId(), first.equipementId(),
                first.categorie(), first.debut(), first.fin(), first.dureeHeures(), first.consommationSimuleeKwh(),
                new BigDecimal("99.000000"), first.origine());

        assertFailure(HttpStatus.UNPROCESSABLE_ENTITY, () -> service.importCsv(day,
                codec.write(List.of(forged, generated.get(1))), "admin"));
        assertFailure(HttpStatus.UNPROCESSABLE_ENTITY, () -> service.importCsv(day,
                codec.write(List.of(first)), "admin"));
        verifyNoInteractions(writer);
    }

    @Test
    void refusesMalformedOrWrongDateFilesWithoutCallingRemoteServicesOrWriting() {
        String header = String.join(",", EnergyCsvCodec.HEADERS);
        assertFailure(HttpStatus.BAD_REQUEST, () -> service.importCsv(day,
                (header + "\r\n1,2,3\r\n").getBytes(java.nio.charset.StandardCharsets.UTF_8), "admin"));
        verifyNoInteractions(campus, profiles, reports, writer);
    }

    @Test
    void reimportingIdenticalDataDoesNotCallRemoteServicesOrReopenTreatedAlerts() {
        arrangeOneEventTwoEquipment();
        byte[] exported = service.generate(day);
        when(writer.insert(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        DailyReport stored = service.importCsv(day, exported, "first-admin");
        reset(campus, profiles, reports, writer);
        when(reports.findById(day.toString())).thenReturn(Optional.of(stored));

        assertThat(service.importCsv(day, exported, "second-admin")).isSameAs(stored);
        verifyNoInteractions(campus, profiles, writer);

        List<EnergyCsvRow> altered = codec.read(exported);
        byte[] different = codec.write(List.of(consumption(altered.get(0), "99"), altered.get(1)));
        assertFailure(HttpStatus.CONFLICT, () -> service.importCsv(day, different, "second-admin"));
        verifyNoInteractions(campus, profiles, writer);
    }

    @Test
    void reexportsAnImportedDayFromItsSavedSnapshotWithoutRemoteCallsOrCurrentProfiles() {
        arrangeOneEventTwoEquipment();
        byte[] exported = service.generate(day);
        when(writer.insert(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        DailyReport stored = service.importCsv(day, exported, "admin");
        reset(campus, profiles, reports, writer);
        when(reports.findById(day.toString())).thenReturn(Optional.of(stored));

        assertThat(service.generate(day)).isEqualTo(exported);
        verifyNoInteractions(campus, profiles, writer);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "A\nB", "ßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßßß"})
    void refusesInvalidSourceCategoriesBeforeGeneratingAnUnimportableCsv(String category) {
        RemoteEvent event = event(1, day.atTime(8, 0), day.atTime(12, 0), "TERMINE");
        RemoteResource invalid = new RemoteResource(100L, "PC", "EQUIPEMENT", category);
        data(List.of(event), List.of(reservation(10, event, event.dateDebut(), event.dateFin(), invalid)));

        assertFailure(HttpStatus.UNPROCESSABLE_ENTITY, () -> service.generate(day));
        verifyNoInteractions(writer);
    }

    @Test
    void handlesACompetingIdenticalImportWithoutDuplicatingReportsOrAlerts() {
        arrangeOneEventTwoEquipment();
        byte[] exported = service.generate(day);
        when(writer.insert(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        DailyReport stored = service.importCsv(day, exported, "admin");
        reset(writer, reports);
        when(reports.findById(day.toString())).thenReturn(Optional.empty(), Optional.of(stored));
        when(writer.insert(any(), anyList())).thenThrow(new DuplicateKeyException("concurrent insert"));

        assertThat(service.importCsv(day, exported, "admin")).isSameAs(stored);
    }

    @Test
    void handlesAWrappedMongoWriteConflictByReadingTheCompetingCommittedReport() {
        arrangeOneEventTwoEquipment();
        byte[] exported = service.generate(day);
        when(writer.insert(any(), anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        DailyReport stored = service.importCsv(day, exported, "admin");
        reset(writer, reports);
        when(reports.findById(day.toString())).thenReturn(Optional.empty(), Optional.of(stored));
        MongoException conflict = new MongoException(112, "WriteConflict");
        conflict.addLabel("TransientTransactionError");
        when(writer.insert(any(), anyList())).thenThrow(new IllegalStateException("Transaction rolled back", conflict));

        assertThat(service.importCsv(day, exported, "admin")).isSameAs(stored);
    }

    @Test
    void asksToRetryWhenATransientTransactionConflictHasNoCommittedReportYet() {
        arrangeOneEventTwoEquipment();
        byte[] exported = service.generate(day);
        MongoException conflict = new MongoException(112, "WriteConflict");
        when(writer.insert(any(), anyList())).thenThrow(conflict);

        assertFailure(HttpStatus.CONFLICT, () -> service.importCsv(day, exported, "admin"));
    }

    @Test
    void doesNotTurnMongoUnavailabilityIntoAnImportConflict() {
        arrangeOneEventTwoEquipment();
        byte[] exported = service.generate(day);
        MongoTimeoutException unavailable = new MongoTimeoutException("No MongoDB server");
        unavailable.addLabel("TransientTransactionError");
        when(writer.insert(any(), anyList())).thenThrow(unavailable);

        assertThatThrownBy(() -> service.importCsv(day, exported, "admin")).isSameAs(unavailable);
    }

    private void arrangeOneEventTwoEquipment() {
        RemoteEvent event = event(1, day.atTime(8, 0), day.atTime(12, 0), "TERMINE");
        data(List.of(event), List.of(reservation(10, event, event.dateDebut(), event.dateFin(), equipment(100), equipment(101))));
    }

    private void data(List<RemoteEvent> events, List<RemoteReservation> reservations) {
        when(campus.load()).thenReturn(new CampusDataSnapshot(events, reservations));
        when(profiles.findAll()).thenReturn(List.of(EquipmentProfile.builder().id("ORDINATEUR")
                .categorie("ORDINATEUR").seuilNormalKwhParHeure(new BigDecimal("0.5")).build()));
    }

    private RemoteEvent event(long id, LocalDateTime start, LocalDateTime end, String status) {
        return new RemoteEvent(id, "Atelier " + id, start, end, 500L, status);
    }

    private RemoteResource equipment(long id) {
        return new RemoteResource(id, "PC " + id, "EQUIPEMENT", "Ordinateur");
    }

    private RemoteReservation reservation(long id, RemoteEvent event, LocalDateTime start, LocalDateTime end,
            RemoteResource... equipment) {
        java.util.ArrayList<RemoteResource> resources = new java.util.ArrayList<>(List.of(equipment));
        resources.add(new RemoteResource(500L, "B12", "SALLE", "Salle informatique"));
        return new RemoteReservation(id, start, end, "CONFIRMEE", event.id(), resources);
    }

    private EnergyCsvRow consumption(EnergyCsvRow row, String value) {
        return new EnergyCsvRow(row.date(), row.evenementId(), row.reservationId(), row.equipementId(), row.categorie(),
                row.debut(), row.fin(), row.dureeHeures(), new BigDecimal(value).setScale(6), row.seuilNormalKwh(), row.origine());
    }

    private void assertFailure(HttpStatus status, org.assertj.core.api.ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(ApiException.class,
                exception -> assertThat(exception.getStatus()).isEqualTo(status));
    }
}
