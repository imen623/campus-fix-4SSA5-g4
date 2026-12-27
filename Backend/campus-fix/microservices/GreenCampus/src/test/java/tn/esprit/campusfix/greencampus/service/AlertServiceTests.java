package tn.esprit.campusfix.greencampus.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;
import tn.esprit.campusfix.greencampus.dto.request.TreatAlertRequest;
import tn.esprit.campusfix.greencampus.exception.ApiException;
import tn.esprit.campusfix.greencampus.mapper.GreenCampusMapper;
import tn.esprit.campusfix.greencampus.repository.EcologicalAlertRepository;

class AlertServiceTests {
    private static final Instant NOW = Instant.parse("2026-12-21T12:00:00Z");
    private static final String ALERT_ID = "2026-12-20:12:34";
    private final EcologicalAlertRepository repository = mock(EcologicalAlertRepository.class);
    private final AlertService service = new AlertServiceImpl(repository, new GreenCampusMapper(),
            Clock.fixed(NOW, ZoneId.of("Africa/Tunis")));

    @Test
    void treatmentRecordsAuthenticatedActorAndClockTime() {
        when(repository.findById(ALERT_ID)).thenReturn(Optional.of(openAlert()));
        when(repository.traiterSiOuverte(ALERT_ID, "Verification effectuee", NOW, "keycloak-sub"))
                .thenReturn(1L);

        var response = service.traiter(ALERT_ID, new TreatAlertRequest("  Verification effectuee  "), "keycloak-sub");

        assertThat(response.statut()).isEqualTo(AlertStatus.TRAITEE);
        assertThat(response.traiteeLe()).isEqualTo(NOW);
        assertThat(response.traiteePar()).isEqualTo("keycloak-sub");
        verify(repository).traiterSiOuverte(ALERT_ID, "Verification effectuee", NOW, "keycloak-sub");
    }

    @Test
    void competingTreatmentCannotOverwriteAnotherResponsiblePerson() {
        EcologicalAlert stored = openAlert();
        when(repository.findById(ALERT_ID)).thenReturn(Optional.of(stored));
        when(repository.traiterSiOuverte(ALERT_ID, null, NOW, "second-responsable")).thenReturn(0L);

        assertThatThrownBy(() -> service.traiter(ALERT_ID, new TreatAlertRequest(null), "second-responsable"))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        assertThat(stored.getStatut()).isEqualTo(AlertStatus.OUVERTE);
    }

    @Test
    void treatmentRequiresAnAuthenticatedIdentity() {
        assertThatThrownBy(() -> service.traiter(ALERT_ID, new TreatAlertRequest(null), " "))
                .isInstanceOfSatisfying(ApiException.class,
                        error -> assertThat(error.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verifyNoInteractions(repository);
    }

    private EcologicalAlert openAlert() {
        return EcologicalAlert.builder().id(ALERT_ID).build();
    }
}
