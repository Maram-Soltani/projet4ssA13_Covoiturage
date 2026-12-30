package tn.esprit.reclamation.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.*;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
@Configuration
@EnableRabbit
public class RabbitConfig {
    // fonctionnalites 5, 6, 7
    public static final String EXCHANGE = "reclamation.exchange";
    // remboursement et annulation de trajet (hors des 7 fonctionnalites)
    public static final String EXCHANGE_COVOITURAGE = "covoiturage.events";

    @Bean
    MessageConverter jsonConverter(ObjectMapper mapper) {
        return new Jackson2JsonMessageConverter(mapper);
    }

    @Bean
    Declarables topologie() {
        TopicExchange exchange = new TopicExchange(EXCHANGE);
        TopicExchange covoiturage = new TopicExchange(EXCHANGE_COVOITURAGE);
        TopicExchange reservationExchange = new TopicExchange("reservation.events");
        Queue creation = new Queue("messagerie.created.queue");
        Queue decision = new Queue("messagerie.decision.queue");
        Queue reputation = new Queue("utilisateur.reputation.queue");
        Queue paiement = new Queue("paiement.remboursement.queue");
        Queue resultat = new Queue("reclamation.remboursement.queue");
        Queue trajet = new Queue("reclamation.trajet.queue");
        Queue reclamationReservation = new Queue("reclamation.reservation.complaint.queue");

        return new Declarables(exchange, covoiturage, reservationExchange,
                creation, decision, reputation, paiement, resultat, trajet,
                reclamationReservation,

                BindingBuilder.bind(creation).to(exchange).with("reclamation.created"),
                BindingBuilder.bind(decision).to(exchange).with("reclamation.decision.*"),
                BindingBuilder.bind(reputation).to(exchange).with("reclamation.driver.accepted"),
                BindingBuilder.bind(paiement).to(covoiturage).with("reclamation.remboursement.demande"),
                BindingBuilder.bind(resultat).to(covoiturage).with("paiement.remboursement.resultat"),
                BindingBuilder.bind(reclamationReservation)
                        .to(reservationExchange)
                        .with("reservation.complaint.requested"),
                BindingBuilder.bind(trajet).to(covoiturage).with("trajet.annule")
        );


    }
}
