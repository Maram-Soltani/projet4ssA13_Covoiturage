package com.example.commande_service.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    // --- envoi : TrajetTermine (déjà en place) ---
    @Bean
    TopicExchange trajetExchange() {
        return new TopicExchange("trajet.exchange");
    }

    // --- réception : événements de Réservation ---
    @Bean
    TopicExchange reservationExchange() {
        return new TopicExchange("reservation.exchange");
    }

    @Bean
    Queue trajetReservationsQueue() {
        return new Queue("trajet.reservations", true);
    }

    @Bean
    Binding bindingConfirmee() {
        return BindingBuilder.bind(trajetReservationsQueue())
                .to(reservationExchange()).with("reservation.confirmee");
    }

    @Bean
    Binding bindingAnnulee() {
        return BindingBuilder.bind(trajetReservationsQueue())
                .to(reservationExchange()).with("reservation.annulee");
    }

    @Bean
    MessageConverter jsonConverter() {
        return new JacksonJsonMessageConverter();
    }
}