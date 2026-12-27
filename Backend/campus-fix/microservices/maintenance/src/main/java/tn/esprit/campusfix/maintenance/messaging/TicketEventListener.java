package tn.esprit.campusfix.maintenance.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.esprit.campusfix.maintenance.config.RabbitMQConfig;

@Component
public class TicketEventListener {

    @RabbitListener(queues = RabbitMQConfig.QUEUE_AFFECTE)
    public void receiveAffecte(String message) {
        System.out.println("Received from RabbitMQ: " + message);
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_CLOTURE)
    public void receiveCloture(String message) {
        System.out.println("Received from RabbitMQ: " + message);
    }
}