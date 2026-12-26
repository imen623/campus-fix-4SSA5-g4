package tn.esprit.campusfix.lostfound.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tn.esprit.campusfix.lostfound.config.RabbitMQConfig;
import tn.esprit.campusfix.lostfound.entity.Declaration;
import tn.esprit.campusfix.lostfound.entity.Reclamation;

@Component
@Slf4j
@RequiredArgsConstructor
public class LostFoundEventProducer {

    private final ObjectProvider<RabbitTemplate> rabbitTemplateProvider;

    @Value("${lostfound.rabbitmq.enabled:true}")
    private boolean rabbitEnabled;

    /** Un utilisateur reclame un objet trouve. */
    public void publishReclamationCreated(Reclamation reclamation) {
        publishAfterCommit(RabbitMQConfig.ROUTING_KEY_RECLAMATION_CREATED,
                LostFoundEvent.of("RECLAMATION_CREATED", reclamation.getDeclaration(), reclamation));
    }

    /** Un objet trouve vient d'etre declare. */
    public void publishObjetRetrouve(Declaration declaration) {
        publishAfterCommit(RabbitMQConfig.ROUTING_KEY_OBJET_RETROUVE,
                LostFoundEvent.of("OBJET_RETROUVE", declaration, null));
    }

    /** La declaration passe a RESOLU ; reclamation est null si le statut a ete change directement. */
    public void publishObjetRestitue(Declaration declaration, Reclamation reclamation) {
        publishAfterCommit(RabbitMQConfig.ROUTING_KEY_OBJET_RESTITUE,
                LostFoundEvent.of("OBJET_RESTITUE", declaration, reclamation));
    }

    // Apres le commit : aucun evenement n'est emis pour une operation finalement annulee.
    private void publishAfterCommit(String routingKey, LostFoundEvent payload) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            sendEvent(routingKey, payload);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sendEvent(routingKey, payload);
            }
        });
    }

    private void sendEvent(String routingKey, LostFoundEvent payload) {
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
            log.info("Message RabbitMQ publie [{}]: declarationId={}", routingKey, payload.getDeclarationId());
        } catch (Exception ex) {
            log.warn("Echec non bloquant de publication RabbitMQ [{}]: {}", routingKey, ex.getMessage());
        }
    }
}
