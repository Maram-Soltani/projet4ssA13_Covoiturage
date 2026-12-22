package com.covoiturage.paiement.dto;
import com.covoiturage.paiement.entity.StatutRetrait;
import jakarta.validation.constraints.NotNull;
public record TraitementRequest(@NotNull StatutRetrait statut) { }
