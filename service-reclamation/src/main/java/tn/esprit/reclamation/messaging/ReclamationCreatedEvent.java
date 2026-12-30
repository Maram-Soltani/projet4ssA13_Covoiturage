package tn.esprit.reclamation.messaging;

public record ReclamationCreatedEvent(Long reclamationId, Long passagerId, String titre,
                                      String type, String priorite) {}
