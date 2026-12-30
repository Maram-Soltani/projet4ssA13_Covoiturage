package com.covoiturage.paiement.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record RechargeRequest(@NotNull @DecimalMin("0.01") BigDecimal montant) { }
