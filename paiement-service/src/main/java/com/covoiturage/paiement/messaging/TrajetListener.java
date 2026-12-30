package com.covoiturage.paiement.messaging;

import com.covoiturage.paiement.client.ReservationClient;
import com.covoiturage.paiement.service.PortefeuilleService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TrajetListener {

    private final ReservationClient reservationClient;
    private final PortefeuilleService service;
    private final ObjectMapper mapper;

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(value = "paiement.trajet-termine", durable = "true"),
            exchange = @Exchange(value = "trajet.exchange", type = ExchangeTypes.TOPIC),
            key = "trajet.termine"))
    public void trajetTermine(Message message) {
        try {
            long trajetId = mapper.readTree(message.getBody()).path("trajetId").asLong();
            log.info("Evenement recu trajet.termine : trajet {}", trajetId);
            for (var r : reservationClient.parTrajet(trajetId)) {
                if (!"TERMINEE".equals(r.statut())) continue;
                try {
                    service.regler(r.id());
                    log.info("Conducteur paye pour la reservation {}", r.id());
                } catch (RuntimeException e) {
                    log.warn("Reservation {} non reglee : {}", r.id(), e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Evenement trajet.termine non traite", e);
        }
    }
}