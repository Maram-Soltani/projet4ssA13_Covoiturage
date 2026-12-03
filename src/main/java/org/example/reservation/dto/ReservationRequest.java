package org.example.reservation.dto;

import java.math.BigDecimal;

public record ReservationRequest(Long trajetId, Long passagerId,
                                 int nbPlaces, BigDecimal prixUnitaire) {}