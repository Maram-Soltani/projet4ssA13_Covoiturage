package org.example.reservation.events;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.reservation.messaging.RabbitConfig;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Envoie le message APRÈS le commit : jamais d'événement pour une réservation non enregistrée
@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationEventPublisher {

    private final AmqpTemplate amqp;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ReservationCreated e) {
        send(RabbitConfig.KEY_CREATED, e);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ReservationConfirmed e) {
        send(RabbitConfig.KEY_CONFIRMED, e);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ReservationComplaintRequested e) {
        send(RabbitConfig.KEY_COMPLAINT, e);
    }

    private void send(String routingKey, Object event) {
        try {
            amqp.convertAndSend(RabbitConfig.EXCHANGE, routingKey, event);
            log.info("Événement publié : {} {}", routingKey, event);
        } catch (Exception ex) {
            log.error("Échec de publication de {} : {}", routingKey, ex.getMessage());
        }
    }
}
