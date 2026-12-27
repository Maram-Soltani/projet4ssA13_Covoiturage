package org.example.reservation.events;

import org.example.reservation.entities.Reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Fonctionnalité 6 : destinataire = Message (reçu de réservation)
public record ReservationConfirmed(Long reservationId, Long trajetId, Long passagerId,
                                   int nbPlaces, BigDecimal prixUnitaire, BigDecimal montantTotal,
                                   String statut, LocalDateTime occurredAt) {

    public static ReservationConfirmed of(Reservation r) {
        return new ReservationConfirmed(r.getId(), r.getTrajetId(), r.getPassagerId(),
                r.getNbPlaces(), r.getPrixUnitaire(), r.getMontantTotal(),
                r.getStatut().name(), LocalDateTime.now());
    }
}
