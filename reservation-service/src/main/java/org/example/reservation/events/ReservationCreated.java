package org.example.reservation.events;

import org.example.reservation.entities.Reservation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Fonctionnalité 5 : destinataire = Message (récapitulatif)
public record ReservationCreated(Long reservationId, Long trajetId, Long passagerId,
                                 int nbPlaces, BigDecimal prixUnitaire, BigDecimal montantTotal,
                                 String statut, LocalDateTime dateCreation, LocalDateTime occurredAt) {

    public static ReservationCreated of(Reservation r) {
        return new ReservationCreated(r.getId(), r.getTrajetId(), r.getPassagerId(),
                r.getNbPlaces(), r.getPrixUnitaire(), r.getMontantTotal(),
                r.getStatut().name(), r.getDateCreation(), LocalDateTime.now());
    }
}
