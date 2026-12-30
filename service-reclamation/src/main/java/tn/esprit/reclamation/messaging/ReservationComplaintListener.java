package tn.esprit.reclamation.messaging;
import tn.esprit.reclamation.dto.ReservationComplaintRequested;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class ReservationComplaintListener {

    @RabbitListener(
            queues = "reclamation.reservation.complaint.queue"
    )
    public void recevoirReclamation(
            ReservationComplaintRequested event) {

        log.info("Réclamation reçue depuis Reservation Service");
        log.info("Reservation ID: {}", event.reservationId());
        log.info("Trajet ID: {}", event.trajetId());
        log.info("Passager ID: {}", event.passagerId());
        log.info("Motif: {}", event.motif());
        log.info("Description: {}", event.description());
        log.info("Date: {}", event.occurredAt());
    }
}