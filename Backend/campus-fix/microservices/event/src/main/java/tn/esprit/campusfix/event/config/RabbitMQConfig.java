package tn.esprit.campusfix.event.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration de RabbitMQ pour le microservice Event.
 */
@Configuration
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);

    public static final String EXCHANGE_EVENTS = "campusfix.events";
    public static final String EVENT_QUEUE = "eventQueue";
    public static final String EVENT_ROUTING_PATTERN = "event.#";
    public static final String ROUTING_KEY_REGISTRATION_CREATED = "event.registration.created";

    @Bean
    public TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE_EVENTS, true, false);
    }

    @Bean
    public Queue eventQueue() {
        return new Queue(EVENT_QUEUE, true, false, false);
    }

    @Bean
    public Binding eventBinding(Queue eventQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(eventQueue).to(eventsExchange).with(EVENT_ROUTING_PATTERN);
    }

    @Bean
    @ConditionalOnProperty(name = "spring.rabbitmq.dynamic", havingValue = "true", matchIfMissing = true)
    public ApplicationRunner declareEventTopology(AmqpAdmin admin) {
        return args -> {
            try {
                admin.initialize();
            } catch (AmqpException ex) {
                log.warn("Declaration de la topologie RabbitMQ Event differee : {}", ex.getMessage());
            }
        };
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
