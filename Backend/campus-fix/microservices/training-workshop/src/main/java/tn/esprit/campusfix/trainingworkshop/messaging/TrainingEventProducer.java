package tn.esprit.campusfix.trainingworkshop.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.trainingworkshop.config.RabbitMQConfig;
import tn.esprit.campusfix.trainingworkshop.entities.Inscription;

@Component
@Slf4j
@RequiredArgsConstructor
public class TrainingEventProducer {

    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    @Value("${training.rabbitmq.enabled:true}")
    private boolean rabbitEnabled;

    public void publishInscriptionCreated(Inscription inscription) {
        sendEvent(RabbitMQConfig.ROUTING_KEY_INSCRIPTION_CREATED,
                TrainingInscriptionEvent.fromInscription(inscription, "INSCRIPTION_CREATED"));
    }

    public void publishInscriptionPromoted(Inscription inscription) {
        sendEvent(RabbitMQConfig.ROUTING_KEY_INSCRIPTION_PROMOTED,
                TrainingInscriptionEvent.fromInscription(inscription, "INSCRIPTION_PROMOTED"));
    }

    public void publishInscriptionCancelled(Inscription inscription) {
        sendEvent(RabbitMQConfig.ROUTING_KEY_INSCRIPTION_CANCELLED,
                TrainingInscriptionEvent.fromInscription(inscription, "INSCRIPTION_CANCELLED"));
    }

    private void sendEvent(String routingKey, TrainingInscriptionEvent payload) {
        if (!rabbitEnabled) {
            log.debug("Publication RabbitMQ desactivee pour {}", routingKey);
            return;
        }
        RabbitTemplate rabbitTemplate = rabbitTemplateProvider.getIfAvailable();
        if (rabbitTemplate == null) {
            log.debug("RabbitTemplate indisponible, message {} ignore", routingKey);
            return;
        }
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_EVENTS, routingKey, payload);
            log.info("Message RabbitMQ publie [{}]: inscriptionId={}", routingKey, payload.getInscriptionId());
        } catch (Exception ex) {
            log.warn("Echec non bloquant de publication RabbitMQ [{}]: {}", routingKey, ex.getMessage());
        }
    }
}
