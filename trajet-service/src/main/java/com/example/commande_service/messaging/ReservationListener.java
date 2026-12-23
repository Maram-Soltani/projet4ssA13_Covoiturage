package com.example.commande_service.messaging;

import com.example.commande_service.dto.ReservationEvent;
import com.example.commande_service.services.TrajetService;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ReservationListener {

    private final TrajetService service;

    @RabbitListener(queues = "trajet.reservations")
    public void recevoir(ReservationEvent event,
                         @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String cle) {
        if ("reservation.confirmee".equals(cle)) {
            service.appliquerReservation("CONFIRMEE", event);
        } else if ("reservation.annulee".equals(cle)) {
            service.appliquerReservation("ANNULEE", event);
        }
    }
}