package tn.esprit.campusfix.intervention;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Status;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import tn.esprit.campusfix.intervention.health.InterventionHealthIndicator;

import static org.assertj.core.api.Assertions.assertThat;

class InterventionHealthIndicatorTests {
    private SingleConnectionDataSource dataSource;
    private JdbcTemplate jdbc;
    private InterventionHealthIndicator indicator;

    @BeforeEach
    void createEmptySchema() {
        dataSource = new SingleConnectionDataSource(
                "jdbc:h2:mem:health-" + UUID.randomUUID() + ";MODE=MySQL", "sa", "", true);
        jdbc = new JdbcTemplate(dataSource);
        for (String statement : List.of(
                "CREATE TABLE interventions (id BIGINT PRIMARY KEY)",
                "CREATE TABLE inspections (id BIGINT PRIMARY KEY)",
                "CREATE TABLE rapports_intervention (id BIGINT PRIMARY KEY)",
                "CREATE TABLE elements_inspection (id BIGINT PRIMARY KEY)",
                "CREATE TABLE elements (id BIGINT PRIMARY KEY)",
                "CREATE TABLE codes (id BIGINT PRIMARY KEY)")) {
            jdbc.execute(statement);
        }
        indicator = new InterventionHealthIndicator(jdbc);
    }

    @AfterEach
    void closeDatabase() {
        dataSource.destroy();
    }

    @Test
    void emptyButAccessibleTablesAreHealthy() {
        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails().get("tables")).isEqualTo(Map.of(
                "interventions", "accessible",
                "inspections", "accessible",
                "rapports_intervention", "accessible",
                "elements_inspection", "accessible",
                "elements", "accessible",
                "codes", "accessible"));
    }

    @Test
    void missingTableMakesTheServiceUnhealthy() {
        jdbc.execute("DROP TABLE codes");

        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("message").doesNotContainKey("tables");
    }
}
