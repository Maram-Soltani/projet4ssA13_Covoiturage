package org.example.reservation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TrajetDto(Long id, int placesRestantes,
                        BigDecimal prixParPlace, String statut) {}
