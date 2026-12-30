package tn.esprit.campusfix.trainingworkshop.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.ApplicationRunner;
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

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);
    public static final String TRAINING_WORKSHOP_QUEUE = "trainingWorkshopQueue";
    public static final String TRAINING_ROUTING_PATTERN = "training.#";

    public static final String EXCHANGE_EVENTS = "campusfix.events";
    public static final String ROUTING_KEY_INSCRIPTION_CREATED = "training.inscription.created";
    public static final String ROUTING_KEY_INSCRIPTION_PROMOTED = "training.inscription.promoted";
    public static final String ROUTING_KEY_INSCRIPTION_CANCELLED = "training.inscription.cancelled";

    @Bean
    public TopicExchange trainingEventsExchange() {
        return new TopicExchange(EXCHANGE_EVENTS, true, false);
    }

    @Bean
    public Queue trainingWorkshopQueue() {
        return new Queue(TRAINING_WORKSHOP_QUEUE, true, false, false);
    }

    @Bean
    public Binding trainingWorkshopQueueBinding(Queue trainingWorkshopQueue, TopicExchange trainingEventsExchange) {
        return BindingBuilder.bind(trainingWorkshopQueue).to(trainingEventsExchange).with(TRAINING_ROUTING_PATTERN);
    }

    @Bean
    @ConditionalOnProperty(name = "spring.rabbitmq.dynamic", havingValue = "true", matchIfMissing = true)
    public ApplicationRunner declareTrainingTopology(AmqpAdmin admin) {
        return args -> {
            try {
                admin.initialize();
            } catch (AmqpException exception) {
                log.warn("Declaration de la file Training differee : {}", exception.getMessage());
            }
        };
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
