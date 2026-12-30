package com.esprit.message_service.messaging;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@org.springframework.scheduling.annotation.EnableScheduling
public class RabbitConfig {
    @Bean TopicExchange events() { return new TopicExchange("reservation.events"); }

    @Bean Queue confirmedQueue() { return new Queue("message.reservation.confirmed"); }

    @Bean Binding confirmedBinding() {
        return BindingBuilder.bind(confirmedQueue()).to(events()).with("reservation.confirmed");
    }

    @Bean Queue cancelledQueue() { return new Queue("message.reservation.cancelled"); }

    @Bean Binding cancelledBinding() {
        return BindingBuilder.bind(cancelledQueue()).to(events()).with("reservation.cancelled");
    }

    @Bean Queue finishedQueue() { return new Queue("message.trajet.finished"); }

    @Bean Binding finishedBinding() {
        return BindingBuilder.bind(finishedQueue()).to(events()).with("trajet.finished");
    }

    // Trajet, Reservation and Reclamation also publish on covoiturage.events
    @Bean TopicExchange covoiturageEvents() { return new TopicExchange("covoiturage.events"); }
    @Bean Binding confirmedCovoiturageBinding() {
        return BindingBuilder.bind(confirmedQueue()).to(covoiturageEvents()).with("reservation.confirmed");
    }
    @Bean Binding cancelledCovoiturageBinding() {
        return BindingBuilder.bind(cancelledQueue()).to(covoiturageEvents()).with("reservation.cancelled");
    }
    @Bean Binding finishedCovoiturageBinding() {
        return BindingBuilder.bind(finishedQueue()).to(covoiturageEvents()).with("trajet.finished");
    }
}
