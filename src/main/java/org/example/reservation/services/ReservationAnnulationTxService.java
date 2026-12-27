package org.example.reservation.services;

import lombok.RequiredArgsConstructor;
import org.example.reservation.dto.AnnulationRequest;
import org.example.reservation.entities.Annulation;
import org.example.reservation.entities.HistoriqueStatut;
import org.example.reservation.entities.Reservation;
import org.example.reservation.entities.enums.StatutReservation;
import org.example.reservation.repositories.ReservationRepository;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class ReservationAnnulationTxService {

    private final ReservationRepository reservationRepository;
    private final RabbitTemplate rabbit;

    @Transactional
    public Reservation enregistrerAnnulation(
            Long idReservation,
            AnnulationRequest request) {

        Reservation r = reservationRepository.findById(idReservation)
                .orElseThrow(() -> new RuntimeException(
                        "Réservation introuvable"));

        StatutReservation ancien = r.getStatut();

        if (ancien != StatutReservation.EN_ATTENTE
                && ancien != StatutReservation.CONFIRMEE) {
            throw new RuntimeException(
                    "Impossible d'annuler cette réservation");
        }

        int pourcentage =
                ancien == StatutReservation.EN_ATTENTE ? 100 : 50;

        Annulation a = new Annulation();

        a.setAnnuleePar(request.annuleePar());
        a.setMotif(request.motif());
        a.setPourcentageRemboursement(pourcentage);

// Lier Annulation à Reservation
        r.setAnnulation(a);

// Calculer après la liaison
        a.setMontantRembourse(a.calculerRemboursement());

// Calculer après avoir associé la réservation
        a.setMontantRembourse(a.calculerRemboursement());

        r.setStatut(StatutReservation.ANNULEE);

        HistoriqueStatut h = new HistoriqueStatut();
        h.setAncienStatut(ancien);
        h.setNouveauStatut(StatutReservation.ANNULEE);
        h.setActeurId(request.annuleePar());

        r.ajouterHistorique(h);

        Reservation saved = reservationRepository.save(r);

        // Envoyer l'événement après le commit
        String json = "{\"trajetId\":" + saved.getTrajetId()
                + ",\"passagerId\":" + saved.getPassagerId() + "}";

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        rabbit.convertAndSend(
                                "covoiturage.events",
                                "reservation.cancelled",
                                json
                        );
                    }
                }
        );

        return saved;
    }
}