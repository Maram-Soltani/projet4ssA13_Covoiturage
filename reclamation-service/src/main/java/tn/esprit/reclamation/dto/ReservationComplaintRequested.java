package tn.esprit.reclamation.dto;

import java.time.LocalDateTime;

public record ReservationComplaintRequested(
        Long reservationId,
        Long trajetId,
        Long passagerId,
        String motif,
        String description,
        LocalDateTime occurredAt
) {}