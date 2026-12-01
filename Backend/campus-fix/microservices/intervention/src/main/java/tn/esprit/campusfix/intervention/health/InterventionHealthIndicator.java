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

    private static final List<String> TABLES = List.of(
            "interventions", "inspections", "rapports_intervention",
            "elements_inspection", "elements", "codes");

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Health health() {
        Map<String, String> tables = new LinkedHashMap<>();
        try {
            jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
                try (Statement statement = connection.createStatement()) {
                    statement.setQueryTimeout(3);
                    for (String table : TABLES) {
                        // Les noms viennent de la liste fixe des tables du microservice.
                        try (ResultSet ignored = statement.executeQuery("SELECT 1 FROM " + table + " LIMIT 1")) {
                            // Une table vide reste saine ; aucune donnee metier n'est lue.
                            tables.put(table, "accessible");
                        }
                    }
                }
                return null;
            });
            log.debug("Controle d'acces aux {} tables d'intervention reussi", TABLES.size());
            return Health.up().withDetail("tables", tables).build();
        } catch (DataAccessException exception) {
            log.debug("Echec du controle des tables d'intervention", exception);
            return Health.down()
                    .withDetail("message", "Une ou plusieurs tables du microservice intervention sont inaccessibles")
                    .build();
        }
    }
}
