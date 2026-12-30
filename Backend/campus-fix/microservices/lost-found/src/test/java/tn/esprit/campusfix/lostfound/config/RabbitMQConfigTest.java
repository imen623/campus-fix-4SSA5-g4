package tn.esprit.campusfix.lostfound.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitMQConfigTest {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void declaresDurableQueueBoundToLostFoundEvents() {
        Queue queue = config.lostFoundQueue();
        TopicExchange exchange = config.lostFoundEventsExchange();
        Binding binding = config.lostFoundEventsBinding(queue, exchange);

        assertEquals("lostFoundQueue", queue.getName());
        assertTrue(queue.isDurable());
        assertFalse(queue.isExclusive());
        assertFalse(queue.isAutoDelete());
        assertEquals("campusfix.events", exchange.getName());
        assertEquals("topic", exchange.getType());
        assertTrue(exchange.isDurable());
        assertFalse(exchange.isAutoDelete());
        assertEquals("lostFoundQueue", binding.getDestination());
        assertEquals(Binding.DestinationType.QUEUE, binding.getDestinationType());
        assertEquals("campusfix.events", binding.getExchange());
        assertEquals("lostfound.#", binding.getRoutingKey());
    }

    @Test
    void declaresTopologyOnStartup() throws Exception {
        AmqpAdmin admin = mock(AmqpAdmin.class);

        config.declareLostFoundTopology(admin).run(null);

        verify(admin).initialize();
    }

    @Test
    void unavailableBrokerDoesNotPreventStartup() {
        AmqpAdmin admin = mock(AmqpAdmin.class);
        doThrow(new AmqpException("RabbitMQ unavailable")).when(admin).initialize();

        assertDoesNotThrow(() -> config.declareLostFoundTopology(admin).run(null));
        verify(admin).initialize();
    }
}
