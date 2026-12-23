package com.example.commande_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ReservationEvent(Long reservationId, Long trajetId,
                               int nbPlaces, String ancienStatut) {}