package com.covoiturage.paiement.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaiementPublisher {

    public static final String EXCHANGE = "covoiturage.exchange";

    private final RabbitTemplate rabbit;

    @Bean
    static TopicExchange covoiturageExchange() {
        return new TopicExchange(EXCHANGE);
    }

    /** routingKey : paiement.bloque, paiement.rembourse, retrait.traite */
    public void publier(String routingKey, Map<String, Object> message) {
        try {
            rabbit.convertAndSend(EXCHANGE, routingKey, message.toString());
            log.info("Evenement envoye {} : {}", routingKey, message);
        } catch (AmqpException e) {
            log.error("RabbitMQ indisponible, evenement non envoye : {}", routingKey, e);
        }
    }
}
