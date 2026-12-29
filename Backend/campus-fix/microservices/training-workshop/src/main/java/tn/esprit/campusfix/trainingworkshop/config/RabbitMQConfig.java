package tn.esprit.campusfix.trainingworkshop.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "training.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitMQConfig {

    public static final String EXCHANGE_EVENTS = "campusfix.events";
    public static final String ROUTING_KEY_INSCRIPTION_CREATED = "training.inscription.created";
    public static final String ROUTING_KEY_INSCRIPTION_PROMOTED = "training.inscription.promoted";
    public static final String ROUTING_KEY_INSCRIPTION_CANCELLED = "training.inscription.cancelled";

    @Bean
    public TopicExchange trainingEventsExchange() {
        return new TopicExchange(EXCHANGE_EVENTS, true, false);
    }

    @Bean
    public MessageConverter trainingJsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate trainingRabbitTemplate(
            ConnectionFactory connectionFactory,
            MessageConverter trainingJsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(trainingJsonMessageConverter);
        return template;
    }
}
