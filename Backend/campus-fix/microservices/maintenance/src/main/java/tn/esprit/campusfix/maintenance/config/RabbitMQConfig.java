package tn.esprit.campusfix.maintenance.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String INTERVENTION_QUEUE = "interventionQueue";

    @Bean
    public Queue interventionQueue() {
        return new Queue(INTERVENTION_QUEUE, true);
    }
}
