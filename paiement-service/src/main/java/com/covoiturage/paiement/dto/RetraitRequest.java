package com.covoiturage.paiement.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record RetraitRequest(@NotNull Long conducteurId, @NotNull @DecimalMin("0.01") BigDecimal montant,
                             @NotBlank String rib) { }
