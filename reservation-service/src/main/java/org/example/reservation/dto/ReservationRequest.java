package org.example.reservation.dto;



public record ReservationRequest(Long trajetId, Long passagerId,
                                 int nbPlaces) {}



