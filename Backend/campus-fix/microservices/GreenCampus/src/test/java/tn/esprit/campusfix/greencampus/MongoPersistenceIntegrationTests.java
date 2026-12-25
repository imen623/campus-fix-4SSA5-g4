package tn.esprit.campusfix.greencampus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import tn.esprit.campusfix.greencampus.client.CampusDataProvider;
import tn.esprit.campusfix.greencampus.domain.AlertStatus;
import tn.esprit.campusfix.greencampus.domain.DailyReport;
import tn.esprit.campusfix.greencampus.domain.EcologicalAlert;
import tn.esprit.campusfix.greencampus.domain.EquipmentProfile;
import tn.esprit.campusfix.greencampus.repository.DailyReportRepository;
import tn.esprit.campusfix.greencampus.repository.EcologicalAlertRepository;
import tn.esprit.campusfix.greencampus.repository.EquipmentProfileRepository;
import tn.esprit.campusfix.greencampus.service.impl.DailyImportWriter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Opt-in only: uses the explicitly named test database, never installs or starts MongoDB. */
@EnabledIfEnvironmentVariable(named = "GREENCAMPUS_TEST_MONGODB_URI",
        matches = "mongodb://.+/campusfix_greencampus_test\\?.*replicaSet=.*")
@SpringBootTest(properties = {
        "spring.mongodb.uri=${GREENCAMPUS_TEST_MONGODB_URI}",
        "eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"
})
class MongoPersistenceIntegrationTests {
    @Autowired private DailyImportWriter writer;
    @Autowired private MongoTemplate mongo;
    @Autowired private DailyReportRepository reports;
    @Autowired private EcologicalAlertRepository alerts;
    @Autowired private EquipmentProfileRepository profiles;
    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private CampusDataProvider campus;
    private final String testId = "test-" + UUID.randomUUID();

    @BeforeEach
    void createCollectionsBeforeTransactions() {
        for (Class<?> type : List.of(DailyReport.class, EcologicalAlert.class, EquipmentProfile.class)) {
            if (!mongo.collectionExists(type)) {
                mongo.createCollection(type);
            }
        }
    }

    @AfterEach
    void cleanOnlyThisTestsDocuments() {
        reports.deleteById(testId);
        alerts.deleteById(testId);
        profiles.deleteById(testId);
    }

    @Test
    void commitsReportAndAlertTogether() {
        writer.insert(report(), List.of(alert()));
        assertThat(reports.findById(testId)).isPresent();
        assertThat(alerts.findById(testId)).isPresent();
    }

    @Test
    void rollsBackReportWhenAnAlertCannotBeInserted() {
        alerts.insert(alert());
        assertThatThrownBy(() -> writer.insert(report(), List.of(alert())))
                .isInstanceOf(DataAccessException.class);
        assertThat(reports.findById(testId)).isEmpty();
        assertThat(alerts.findById(testId)).isPresent();
    }

    @Test
    void preservesDecimalPrecision() {
        profiles.insert(EquipmentProfile.builder().id(testId).categorie(testId)
                .seuilNormalKwhParHeure(new BigDecimal("0.123456")).build());
        assertThat(profiles.findById(testId).orElseThrow().getSeuilNormalKwhParHeure())
                .isEqualByComparingTo("0.123456");
    }

    private DailyReport report() {
        return DailyReport.builder().id(testId).date(LocalDate.of(2000, 1, 1))
                .origineDonnees("SIMULEE").lignes(List.of()).nbAlertes(1).build();
    }

    private EcologicalAlert alert() {
        return EcologicalAlert.builder().id(testId).bilanId(testId).date(LocalDate.of(2000, 1, 1))
                .equipementId(1L).reservationId(1L).evenementId(1L)
                .consommationSimuleeKwh(new BigDecimal("0.3"))
                .seuilNormalKwh(new BigDecimal("0.2")).depassementKwh(new BigDecimal("0.1"))
                .statut(AlertStatus.OUVERTE).build();
    }
}
