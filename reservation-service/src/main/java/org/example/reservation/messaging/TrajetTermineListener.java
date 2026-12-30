package org.example.reservation.messaging;

import lombok.RequiredArgsConstructor;
import org.example.reservation.dto.TrajetTermineMessage;
import org.example.reservation.entities.HistoriqueStatut;
import org.example.reservation.entities.Reservation;
import org.example.reservation.entities.enums.StatutReservation;
import org.example.reservation.repositories.ReservationRepository;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class TrajetTermineListener {

    private final ReservationRepository repository;

    @RabbitListener(queues = "reservation.trajet-termine")
    @Transactional
    public void recevoir(TrajetTermineMessage message) {
        List<Reservation> reservations = repository.findByTrajetId(message.trajetId());

        for (Reservation r : reservations) {
            // seules les réservations confirmées sont terminées
            // (un 2e message identique ne fait donc rien : traitement idempotent)
            if (r.getStatut() == StatutReservation.CONFIRMEE) {
                HistoriqueStatut h = new HistoriqueStatut();
                h.setAncienStatut(StatutReservation.CONFIRMEE);
                h.setNouveauStatut(StatutReservation.TERMINEE);
                h.setActeurId(message.conducteurId());
                r.setStatut(StatutReservation.TERMINEE);
                r.ajouterHistorique(h);
            }
        }
        repository.saveAll(reservations);
        System.out.println("TrajetTermine traité pour le trajet " + message.trajetId());
    }
}