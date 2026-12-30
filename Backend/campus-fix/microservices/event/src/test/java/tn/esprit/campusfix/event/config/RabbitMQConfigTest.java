package tn.esprit.campusfix.event.config;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.boot.DefaultApplicationArguments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class RabbitMQConfigTest {

    private final RabbitMQConfig config = new RabbitMQConfig();

    @Test
    void declaresDurableQueueBoundToEventNamespace() {
        Queue queue = config.eventQueue();
        TopicExchange exchange = config.eventsExchange();
        Binding binding = config.eventBinding(queue, exchange);

        assertThat(queue.getName()).isEqualTo("eventQueue");
        assertThat(queue.isDurable()).isTrue();
        assertThat(queue.isExclusive()).isFalse();
        assertThat(queue.isAutoDelete()).isFalse();
        assertThat(exchange.getName()).isEqualTo("campusfix.events");
        assertThat(exchange.getType()).isEqualTo("topic");
        assertThat(exchange.isDurable()).isTrue();
        assertThat(exchange.isAutoDelete()).isFalse();
        assertThat(binding.isDestinationQueue()).isTrue();
        assertThat(binding.getDestination()).isEqualTo(queue.getName());
        assertThat(binding.getExchange()).isEqualTo(exchange.getName());
        assertThat(binding.getRoutingKey()).isEqualTo("event.#");
    }

    @Test
    void initializesTopologyAtStartup() throws Exception {
        AmqpAdmin admin = mock(AmqpAdmin.class);

        config.declareEventTopology(admin).run(new DefaultApplicationArguments(new String[0]));

        verify(admin).initialize();
    }

    @Test
    void brokerUnavailableDoesNotFailStartup() {
        AmqpAdmin admin = mock(AmqpAdmin.class);
        doThrow(new AmqpConnectException(new RuntimeException("Connection refused")))
                .when(admin).initialize();

        assertDoesNotThrow(() -> config.declareEventTopology(admin)
                .run(new DefaultApplicationArguments(new String[0])));
        verify(admin).initialize();
    }
}
