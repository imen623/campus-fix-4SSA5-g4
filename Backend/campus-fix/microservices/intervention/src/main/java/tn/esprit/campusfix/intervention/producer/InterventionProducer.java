package tn.esprit.campusfix.intervention.producer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.campusfix.intervention.config.RabbitMQConfig;
import tn.esprit.campusfix.intervention.event.InterventionStatutEvent;
import tools.jackson.databind.json.JsonMapper;

@Service
@Slf4j
public class InterventionProducer {

    private final RabbitTemplate rabbitTemplate;
    private final JsonMapper jsonMapper;

    public InterventionProducer(RabbitTemplate rabbitTemplate, JsonMapper jsonMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void envoyerChangementStatut(InterventionStatutEvent evenement) {
        String message = jsonMapper.writeValueAsString(evenement);
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.INTERVENTION_QUEUE, message);
            log.info("Changement de statut envoye a RabbitMQ pour Maintenance : {}", message);
        } catch (AmqpException exception) {
            // La base est deja validee : signaler l'echec de publication avec les identifiants utiles.
            log.error("Echec de publication RabbitMQ : eventId={}, interventionId={}, signalementId={}",
                    evenement.eventId(), evenement.interventionId(), evenement.signalementId(), exception);
        }
    }
}
