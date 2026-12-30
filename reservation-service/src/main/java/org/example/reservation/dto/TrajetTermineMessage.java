package org.example.reservation.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TrajetTermineMessage(Long trajetId, Long conducteurId) {}