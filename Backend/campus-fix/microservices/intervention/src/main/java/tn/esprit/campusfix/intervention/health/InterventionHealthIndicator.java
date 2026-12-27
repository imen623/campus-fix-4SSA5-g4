package tn.esprit.campusfix.intervention.health;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InterventionHealthIndicator implements HealthIndicator {

    private static final List<TableCheck> TABLE_CHECKS = List.of(
            new TableCheck("interventions", "SELECT 1 FROM interventions LIMIT 1"),
            new TableCheck("inspections", "SELECT 1 FROM inspections LIMIT 1"),
            new TableCheck("rapports_intervention", "SELECT 1 FROM rapports_intervention LIMIT 1"),
            new TableCheck("elements_inspection", "SELECT 1 FROM elements_inspection LIMIT 1"),
            new TableCheck("elements", "SELECT 1 FROM elements LIMIT 1"),
            new TableCheck("codes", "SELECT 1 FROM codes LIMIT 1"));

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Health health() {
        Map<String, String> tables = new LinkedHashMap<>();
        try {
            jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
                try (Statement statement = connection.createStatement()) {
                    statement.setQueryTimeout(3);
                    for (TableCheck check : TABLE_CHECKS) {
                        try (ResultSet ignored = statement.executeQuery(check.sql())) {
                            // Une table vide reste saine ; aucune donnee metier n'est lue.
                            tables.put(check.tableName(), "accessible");
                        }
                    }
                }
                return null;
            });
            log.debug("Controle d'acces aux {} tables d'intervention reussi", TABLE_CHECKS.size());
            return Health.up().withDetail("tables", tables).build();
        } catch (DataAccessException exception) {
            log.debug("Echec du controle des tables d'intervention", exception);
            return Health.down()
                    .withDetail("message", "Une ou plusieurs tables du microservice intervention sont inaccessibles")
                    .build();
        }
    }

    private record TableCheck(String tableName, String sql) {
    }
}
