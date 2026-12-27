package org.example.reservation.events;

import org.example.reservation.entities.Reservation;

import java.time.LocalDateTime;

// Fonctionnalité 7 : destinataire = Réclamation
public record ReservationComplaintRequested(Long reservationId, Long trajetId, Long passagerId,
                                            String motif, String description, LocalDateTime occurredAt) {

    public static ReservationComplaintRequested of(Reservation r, String motif, String description) {
        return new ReservationComplaintRequested(r.getId(), r.getTrajetId(), r.getPassagerId(),
                motif, description, LocalDateTime.now());
    }
}
