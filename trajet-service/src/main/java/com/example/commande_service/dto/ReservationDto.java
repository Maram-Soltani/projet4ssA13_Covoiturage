package com.example.commande_service.dto;

public record ReservationDto(Long id, Long trajetId, Long passagerId,
                             int nbPlaces, String statut) {}