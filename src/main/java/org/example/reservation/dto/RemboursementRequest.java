package org.example.reservation.dto;

import java.math.BigDecimal;

public record RemboursementRequest(Long reservationId, Long passagerId, BigDecimal montant) {}
