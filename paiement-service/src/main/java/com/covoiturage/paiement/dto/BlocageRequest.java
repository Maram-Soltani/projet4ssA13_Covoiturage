package com.covoiturage.paiement.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record BlocageRequest(@NotNull Long reservationId, @NotNull Long passagerId,
                             @NotNull @DecimalMin("0.01") BigDecimal montant) { }
