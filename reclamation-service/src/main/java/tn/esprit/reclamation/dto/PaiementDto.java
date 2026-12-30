
package tn.esprit.reclamation.dto;

import java.math.BigDecimal;

public record PaiementDto(
        Long id,
        String type,
        BigDecimal montant,
        String statut,
        Long reservationId
) {}
