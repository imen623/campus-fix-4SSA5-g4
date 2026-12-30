package tn.esprit.campusfix.lostfound.config;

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
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "lostfound.rabbitmq.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);

    // Exchange partage avec event et training-workshop : meme type et memes attributs obligatoires.
    public static final String EXCHANGE_EVENTS = "campusfix.events";
    public static final String LOST_FOUND_QUEUE = "lostFoundQueue";
    public static final String LOST_FOUND_ROUTING_PATTERN = "lostfound.#";
    public static final String ROUTING_KEY_RECLAMATION_CREATED = "lostfound.reclamation.created";
    public static final String ROUTING_KEY_OBJET_RETROUVE = "lostfound.objet.retrouve";
    public static final String ROUTING_KEY_OBJET_RESTITUE = "lostfound.objet.restitue";

    @Bean
    public TopicExchange lostFoundEventsExchange() {
        return new TopicExchange(EXCHANGE_EVENTS, true, false);
    }

    @Bean
    public Queue lostFoundQueue() {
        return new Queue(LOST_FOUND_QUEUE, true, false, false);
    }

    @Bean
    public Binding lostFoundEventsBinding(Queue lostFoundQueue, TopicExchange lostFoundEventsExchange) {
        return BindingBuilder.bind(lostFoundQueue).to(lostFoundEventsExchange).with(LOST_FOUND_ROUTING_PATTERN);
    }

    @Bean
    @ConditionalOnProperty(name = "spring.rabbitmq.dynamic", havingValue = "true", matchIfMissing = true)
    public ApplicationRunner declareLostFoundTopology(AmqpAdmin admin) {
        return args -> {
            try {
                admin.initialize();
            } catch (AmqpException ex) {
                log.warn("RabbitMQ topology declaration unavailable: {}", ex.getMessage());
            }
        };
    }

    @Bean
    public MessageConverter lostFoundJsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate lostFoundRabbitTemplate(
            ConnectionFactory connectionFactory,
            MessageConverter lostFoundJsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(lostFoundJsonMessageConverter);
        return template;
    }
}
