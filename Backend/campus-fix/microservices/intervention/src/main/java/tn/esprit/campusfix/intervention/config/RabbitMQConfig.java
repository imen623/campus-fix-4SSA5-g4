package tn.esprit.campusfix.intervention.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitMQConfig {

    // Changements de statut destines au futur consommateur Maintenance.
    public static final String INTERVENTION_QUEUE = "interventionQueue";

    @Bean
    public Queue interventionQueue() {
        return new Queue(INTERVENTION_QUEUE, true);
    }
}
