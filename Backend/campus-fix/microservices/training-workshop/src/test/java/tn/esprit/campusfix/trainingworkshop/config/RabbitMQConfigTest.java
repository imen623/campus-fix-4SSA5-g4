package tn.esprit.campusfix.trainingworkshop.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.DefaultApplicationArguments;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RabbitMQConfigTest {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void declaresDurableQueueBoundOnlyToTrainingEvents() {
        Queue queue = config.trainingWorkshopQueue();
        TopicExchange exchange = config.trainingEventsExchange();
        Binding binding = config.trainingWorkshopQueueBinding(queue, exchange);

        assertAll(
                () -> assertEquals("trainingWorkshopQueue", queue.getName()),
                () -> assertTrue(queue.isDurable()),
                () -> assertFalse(queue.isExclusive()),
                () -> assertFalse(queue.isAutoDelete()),
                () -> assertEquals("campusfix.events", exchange.getName()),
                () -> assertEquals("topic", exchange.getType()),
                () -> assertTrue(exchange.isDurable()),
                () -> assertFalse(exchange.isAutoDelete()),
                () -> assertEquals("trainingWorkshopQueue", binding.getDestination()),
                () -> assertTrue(binding.isDestinationQueue()),
                () -> assertEquals("campusfix.events", binding.getExchange()),
                () -> assertEquals("training.#", binding.getRoutingKey()));
    }

    @Test
    void declaresTopologyAtStartupBeforeFirstPublication() throws Exception {
        AmqpAdmin admin = mock(AmqpAdmin.class);

        config.declareTrainingTopology(admin).run(new DefaultApplicationArguments());

        verify(admin).initialize();
    }

    @Test
    void unavailableBrokerDoesNotPreventStartup() {
        AmqpAdmin admin = mock(AmqpAdmin.class);
        doThrow(new AmqpConnectException(new RuntimeException("Broker unavailable"))).when(admin).initialize();

        assertDoesNotThrow(() -> config.declareTrainingTopology(admin).run(new DefaultApplicationArguments()));
        verify(admin).initialize();
    }
}
