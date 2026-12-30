package tn.esprit.reclamation.messaging;

import java.math.BigDecimal;

public record RemboursementDemande(Long decisionId, Long reclamationId, Long paiementId, BigDecimal montant) {}
