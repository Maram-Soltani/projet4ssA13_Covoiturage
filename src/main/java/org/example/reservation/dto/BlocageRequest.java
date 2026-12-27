package org.example.reservation.dto;

import java.math.BigDecimal;

public record BlocageRequest(
        Long reservationId,
        Long passagerId,
        BigDecimal montant
) {}