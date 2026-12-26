package tn.esprit.campusfix.event.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.event.config.RabbitMQConfig;

/**
 * Producteur de messages RabbitMQ pour les événements du domaine.
 */
@Component
public class EventMessageProducer {

    private static final Logger log = LoggerFactory.getLogger(EventMessageProducer.class);

    private final RabbitTemplate rabbitTemplate;

    public EventMessageProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Publie le message d'inscription créée dans l'exchange topic "campusfix.events".
     * Si RabbitMQ est indisponible, l'erreur est journalisée et l'opération ne lève pas d'exception.
     *
     * @param event Événement d'inscription à publier
     */
    public void envoyerEventRegistrationCreated(EventRegistrationCreatedEvent event) {
        try {
            log.info("Publication du message EventRegistrationCreated dans RabbitMQ : {}", event);
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_EVENTS,
                    RabbitMQConfig.ROUTING_KEY_REGISTRATION_CREATED,
                    event
            );
            log.info("Message publié avec succès dans RabbitMQ pour l'événement ID {}", event.getEventId());
        } catch (Exception ex) {
            log.error("Échec de la publication du message RabbitMQ pour l'inscription de l'utilisateur {} à l'événement {}. RabbitMQ est potentiellement indisponible : {}",
                    event.getUtilisateurId(), event.getEventId(), ex.getMessage(), ex);
        }
    }
}
