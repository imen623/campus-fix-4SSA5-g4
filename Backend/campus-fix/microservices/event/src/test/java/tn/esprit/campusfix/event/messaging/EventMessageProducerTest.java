package tn.esprit.campusfix.event.messaging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.support.converter.MessageConverter;
import tn.esprit.campusfix.event.config.RabbitMQConfig;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

/**
 * Tests de la publication RabbitMQ : conversion JSON et broker éteint.
 */
class EventMessageProducerTest {

    private final RabbitMQConfig config = new RabbitMQConfig();
    private final MessageConverter converter = config.jsonMessageConverter();
    private final EventRegistrationCreatedEvent message = new EventRegistrationCreatedEvent(
            1L, 101L, LocalDateTime.of(2030, 1, 10, 10, 0), "Hackathon");

    @Test
    @DisplayName("Broker éteint : aucune exception ne remonte à l'inscription")
    void brokerEteint() {
        // Le port 1 n'est pas écouté : la connexion est réellement tentée puis refusée.
        CachingConnectionFactory connexion = new CachingConnectionFactory("localhost", 1);
        connexion.setConnectionTimeout(2000);
        try {
            EventMessageProducer producer =
                    new EventMessageProducer(config.rabbitTemplate(connexion, converter));
            assertThatCode(() -> producer.envoyerEventRegistrationCreated(message)).doesNotThrowAnyException();
        } finally {
            connexion.destroy();
        }
    }

    @Test
    @DisplayName("Le message, date comprise, est converti en JSON")
    void conversionJson() {
        Message converti = converter.toMessage(message, new MessageProperties());
        assertThat(new String(converti.getBody(), StandardCharsets.UTF_8))
                .contains("\"eventId\":1", "\"utilisateurId\":101", "\"dateParticipation\"", "Hackathon");
    }
}
