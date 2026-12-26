package tn.esprit.campusfix.greencampus.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import tn.esprit.campusfix.greencampus.domain.ConsumptionLine;
import tn.esprit.campusfix.greencampus.domain.DailyReport;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;
import tn.esprit.campusfix.greencampus.repository.DailyReportRepository;

class HistoryServiceTests {
    private final DailyReportRepository repository = mock(DailyReportRepository.class);
    private final HistoryService service = new HistoryServiceImpl(repository, new GreenCampusMapper());

    @Test
    void invertedPeriodIsRejectedBeforeAccessingTheDatabase() {
        assertThatThrownBy(() -> service.list(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 19), 0, 20))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @CsvSource({"-1,20", "0,0", "0,101", "0,-1"})
    void invalidPaginationIsRejected(int page, int size) {
        assertThatThrownBy(() -> service.list(null, null, page, size)).isInstanceOf(ApiException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void oneDayPeriodUsesInclusiveBoundsAndReturnsACompactSummary() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        DailyReport report = DailyReport.builder().id(date.toString()).date(date).nbAlertes(2).build();
        when(repository.findByDateBetween(eq(date), eq(date), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(report)));

        var response = service.list(date, date, 0, 20);

        assertThat(response.getContent()).singleElement().satisfies(summary -> {
            assertThat(summary.date()).isEqualTo(date);
            assertThat(summary.origineDonnees()).isEqualTo("SIMULEE");
            assertThat(summary.nbAlertes()).isEqualTo(2);
            assertThat(summary.nombreLignes()).isZero();
        });
    }

    @Test
    void lineFiltersAreCombinedAndRoomMembershipComesFromTheReservation() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        DailyReport report = DailyReport.builder().id(date.toString()).date(date).lignes(List.of(
                line(date, 1L, 10L, 100L, List.of(500L, 501L)),
                line(date, 1L, 11L, 101L, List.of(500L)),
                line(date, 2L, 12L, 100L, List.of(501L)))).build();
        when(repository.findById(date.toString())).thenReturn(Optional.of(report));

        var response = service.lines(date, 1L, 501L, 100L, 0, 20);

        assertThat(response.getTotalElements()).isEqualTo(1);
        assertThat(response.getContent()).singleElement().satisfies(result -> {
            assertThat(result.reservationId()).isEqualTo(10L);
            assertThat(result.salleIds()).containsExactly(500L, 501L);
        });
        assertThat(service.lines(date, 1L, 999L, 100L, 0, 20).getContent()).isEmpty();
    }

    @Test
    void linesHaveStablePaginationAndLargePageNumbersRemainSafe() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        DailyReport report = DailyReport.builder().id(date.toString()).date(date).lignes(List.of(
                line(date, 1L, 11L, 101L, List.of(500L)),
                line(date, 1L, 10L, 101L, List.of(500L)),
                line(date, 1L, 10L, 100L, List.of(500L)))).build();
        when(repository.findById(date.toString())).thenReturn(Optional.of(report));

        var secondPage = service.lines(date, null, null, null, 1, 1);

        assertThat(secondPage.getTotalElements()).isEqualTo(3);
        assertThat(secondPage.getContent()).singleElement().satisfies(result -> {
            assertThat(result.reservationId()).isEqualTo(10L);
            assertThat(result.equipementId()).isEqualTo(101L);
        });
        var distantPage = service.lines(date, null, null, null, Integer.MAX_VALUE, 100);
        assertThat(distantPage.getContent()).isEmpty();
        assertThat(distantPage.getTotalElements()).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, -1})
    void invalidLineFilterIdsAreRejectedBeforeDatabaseAccess(long id) {
        LocalDate date = LocalDate.of(2026, 12, 20);
        assertThatThrownBy(() -> service.lines(date, id, null, null, 0, 20)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.lines(date, null, id, null, 0, 20)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> service.lines(date, null, null, id, 0, 20)).isInstanceOf(ApiException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void missingDailyReportReturnsNotFoundForLineQueries() {
        LocalDate date = LocalDate.of(2026, 12, 20);
        when(repository.findById(date.toString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.lines(date, null, null, null, 0, 20))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private ConsumptionLine line(LocalDate date, Long eventId, Long reservationId, Long equipmentId, List<Long> rooms) {
        return new ConsumptionLine(eventId, "Atelier", reservationId, equipmentId, "PC", "INFORMATIQUE", rooms,
                date.atTime(9, 0), date.atTime(10, 0), BigDecimal.ONE, new BigDecimal("0.5"), BigDecimal.ONE);
    }
}
