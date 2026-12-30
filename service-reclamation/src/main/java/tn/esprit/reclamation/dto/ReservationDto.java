package tn.esprit.reclamation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

public record ReservationDto(
        Long id,
        @JsonProperty("passagerId") Long utilisateurId,
        Long trajetId,
        String statut,
        @JsonAlias({"montantTotal", "prixTotal", "prix"}) BigDecimal montant
) {}
