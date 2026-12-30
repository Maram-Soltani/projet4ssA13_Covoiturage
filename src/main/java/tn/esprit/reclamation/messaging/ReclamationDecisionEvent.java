package tn.esprit.reclamation.messaging;

public record ReclamationDecisionEvent(String eventId, Long reclamationId, Long passagerId,
                                       String decision, String motifRejet) {}
