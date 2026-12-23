package com.example.commande_service.dto;

import java.time.LocalDateTime;

public record TrajetTermineEvent(Long trajetId, Long conducteurId, LocalDateTime dateFin) {}