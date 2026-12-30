package tn.esprit.reclamation.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
@RequiredArgsConstructor
public class EvenementPublisher {
    private final RabbitTemplate rabbit;

    // envoi uniquement apres l'enregistrement en base
    @TransactionalEventListener
    public void publier(EvenementSortant e) {
        String exchange = e.routingKey().startsWith("reclamation.remboursement")
                ? RabbitConfig.EXCHANGE_COVOITURAGE
                : RabbitConfig.EXCHANGE;
        try {
            rabbit.convertAndSend(exchange, e.routingKey(), e.contenu());
        } catch (AmqpException ex) {
            log.error("Evenement non envoye : {}", e, ex);
        }
    }
}
