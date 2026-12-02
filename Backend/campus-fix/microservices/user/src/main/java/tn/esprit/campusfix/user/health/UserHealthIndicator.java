package tn.esprit.campusfix.user.health;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserHealthIndicator implements HealthIndicator {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public Health health() {
        try {
            jdbcTemplate.execute((ConnectionCallback<Void>) connection -> {
                try (Statement statement = connection.createStatement()) {
                    statement.setQueryTimeout(3);
                    // Une table vide est saine : seule l'execution de la requete est verifiee.
                    try (ResultSet ignored = statement.executeQuery("SELECT 1 FROM utilisateurs LIMIT 1")) {
                        // Aucune donnee utilisateur n'est lue.
                    }
                    try (ResultSet ignored = statement.executeQuery("SELECT 1 FROM profils LIMIT 1")) {
                        // Aucune donnee de profil n'est lue.
                    }
                }
                return null;
            });
            return Health.up()
                    .withDetail("tables", Map.of("utilisateurs", "accessible", "profils", "accessible"))
                    .build();
        } catch (DataAccessException exception) {
            return Health.down()
                    .withDetail("message", "Les tables utilisateurs ou profils sont inaccessibles")
                    .build();
        }
    }
}
