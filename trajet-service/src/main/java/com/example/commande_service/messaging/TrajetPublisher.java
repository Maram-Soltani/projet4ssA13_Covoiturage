package com.example.commande_service.messaging;

import com.example.commande_service.dto.TrajetTermineEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class TrajetPublisher {

    private final RabbitTemplate rabbit;

    @TransactionalEventListener
    public void publier(TrajetTermineEvent event) {
        rabbit.convertAndSend("trajet.exchange", "trajet.termine", event);
    }
}