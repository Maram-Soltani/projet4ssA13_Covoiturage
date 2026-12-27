package org.example.reservation.messaging;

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

    // Événements publiés par Réservation (fonctionnalités 5, 6, 7)
    public static final String EXCHANGE = "reservation.events";
    public static final String KEY_CREATED = "reservation.created";
    public static final String KEY_CONFIRMED = "reservation.confirmed";
    public static final String KEY_COMPLAINT = "reservation.complaint.requested";

    @Bean
    TopicExchange reservationExchange() { return new TopicExchange(EXCHANGE); }

    @Bean
    TopicExchange trajetExchange() { return new TopicExchange("trajet.exchange"); }

    @Bean
    Queue trajetTermineQueue() { return new Queue("reservation.trajet-termine", true); }

    @Bean
    Binding bindingTrajetTermine(Queue trajetTermineQueue, TopicExchange trajetExchange) {
        return BindingBuilder.bind(trajetTermineQueue).to(trajetExchange).with("trajet.termine");
    }

    @Bean
    MessageConverter jsonConverter() { return new JacksonJsonMessageConverter(); }

    @Bean
    Queue reclamationComplaintQueue() {
        return new Queue("reclamation.reservation.complaint.queue", true);
    }

    @Bean
    Binding bindingReclamationComplaint(
            Queue reclamationComplaintQueue,
            TopicExchange reservationExchange) {
        return BindingBuilder.bind(reclamationComplaintQueue)
                .to(reservationExchange)
                .with(KEY_COMPLAINT);
    }
}