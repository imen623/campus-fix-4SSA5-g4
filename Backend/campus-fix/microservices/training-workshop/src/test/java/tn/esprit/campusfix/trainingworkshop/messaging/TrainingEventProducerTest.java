package tn.esprit.campusfix.trainingworkshop.messaging;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.campusfix.trainingworkshop.config.RabbitMQConfig;
import tn.esprit.campusfix.trainingworkshop.entities.Formation;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;
import tn.esprit.campusfix.trainingworkshop.entities.Session;
import tn.esprit.campusfix.trainingworkshop.entities.StatutInscription;

@ExtendWith(MockitoExtension.class)
class TrainingEventProducerTest {

    @Mock
    private ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @Test
    void publishInscriptionCreated_sendsToExchange_andDoesNotThrowWhenBrokerDown() {
        Formation formation = new Formation();
        formation.setId(1L);
        formation.setTitre("Spring Boot");
        Session session = new Session();
        session.setId(2L);
        session.setFormation(formation);
        Inscription inscription = new Inscription(
                10L, session, 5L, LocalDateTime.now(), StatutInscription.CONFIRMEE, List.of());

        TrainingEventProducer producer = new TrainingEventProducer(rabbitTemplateProvider);
        ReflectionTestUtils.setField(producer, "rabbitEnabled", true);
        when(rabbitTemplateProvider.getIfAvailable()).thenReturn(rabbitTemplate);

        producer.publishInscriptionCreated(inscription);

        verify(rabbitTemplate).convertAndSend(
                eq(RabbitMQConfig.EXCHANGE_EVENTS),
                eq(RabbitMQConfig.ROUTING_KEY_INSCRIPTION_CREATED),
                any(TrainingInscriptionEvent.class));

        doThrow(new AmqpConnectException(new RuntimeException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(any(String.class), any(String.class), any(Object.class));

        assertDoesNotThrow(() -> producer.publishInscriptionPromoted(inscription));
    }
}
