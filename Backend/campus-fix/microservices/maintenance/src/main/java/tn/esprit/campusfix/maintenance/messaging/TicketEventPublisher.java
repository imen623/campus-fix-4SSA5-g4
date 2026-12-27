package tn.esprit.campusfix.maintenance.messaging;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.maintenance.config.RabbitMQConfig;

@Component
public class TicketEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public TicketEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishTicketAffecte(Long idTicket, Long idTechnicien) {
        String message = "TicketAffecte:idTicket=" + idTicket + ",idTechnicien=" + idTechnicien;
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.ROUTING_KEY_AFFECTE,
                message
        );
        System.out.println("Published: " + message);
    }

    public void publishTicketCloture(Long idTicket) {
        String message = "TicketCloture:idTicket=" + idTicket;
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_NAME,
                RabbitMQConfig.ROUTING_KEY_CLOTURE,
                message
        );
        System.out.println("Published: " + message);
    }
}