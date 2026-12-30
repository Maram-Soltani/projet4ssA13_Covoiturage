
package tn.esprit.reclamation.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import tn.esprit.reclamation.service.RemboursementService;
import tn.esprit.reclamation.service.TrajetAnnuleService;

@Component
@RequiredArgsConstructor
public class EvenementConsumer {

    private final RemboursementService remboursements;
    private final TrajetAnnuleService annulations;

    @RabbitListener(queues = "reclamation.remboursement.queue")
    public void resultat(RemboursementResultat resultat) {
        remboursements.traiterResultat(resultat);
    }

    @RabbitListener(queues = "reclamation.trajet.queue")
    public void trajetAnnule(TrajetAnnule evenement) {
        annulations.traiter(evenement);
    }
}
