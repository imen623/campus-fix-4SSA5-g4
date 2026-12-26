package tn.esprit.campusfix.trainingworkshop.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class IntegrationHealthIndicator implements HealthIndicator {

    @Value("${integration.mock-enabled:true}")
    private boolean mockEnabled;

    @Value("${spring.application.name:training-workshop}")
    private String serviceName;

    @Override
    public Health health() {
        return Health.up()
                .withDetail("service", serviceName)
                .withDetail("mockMode", mockEnabled)
                .build();
    }
}
