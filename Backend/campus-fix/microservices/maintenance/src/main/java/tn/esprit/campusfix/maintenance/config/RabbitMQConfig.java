package tn.esprit.campusfix.maintenance.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_NAME = "ticket.exchange";
    public static final String QUEUE_AFFECTE = "ticket.affecte.queue";
    public static final String QUEUE_CLOTURE = "ticket.cloture.queue";
    public static final String INTERVENTION_QUEUE = "interventionQueue";
    public static final String ROUTING_KEY_AFFECTE = "ticket.affecte";
    public static final String ROUTING_KEY_CLOTURE = "ticket.cloture";

    @Bean
    public Queue interventionQueue() {
        return new Queue(INTERVENTION_QUEUE, true);
    }

    @Bean
    public TopicExchange ticketExchange() {
        return new TopicExchange(EXCHANGE_NAME);
    }

    @Bean
    public Queue ticketAffecteQueue() {
        return QueueBuilder.durable(QUEUE_AFFECTE).build();
    }

    @Bean
    public Queue ticketClotureQueue() {
        return QueueBuilder.durable(QUEUE_CLOTURE).build();
    }

    @Bean
    public Binding affecteBinding(Queue ticketAffecteQueue, TopicExchange ticketExchange) {
        return BindingBuilder.bind(ticketAffecteQueue)
                .to(ticketExchange)
                .with(ROUTING_KEY_AFFECTE);
    }

    @Bean
    public Binding clotureBinding(Queue ticketClotureQueue, TopicExchange ticketExchange) {
        return BindingBuilder.bind(ticketClotureQueue)
                .to(ticketExchange)
                .with(ROUTING_KEY_CLOTURE);
    }
}