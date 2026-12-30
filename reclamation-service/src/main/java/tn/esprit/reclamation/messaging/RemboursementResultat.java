package tn.esprit.reclamation.messaging;

public record RemboursementResultat(Long decisionId, boolean succes, String motif) {}
