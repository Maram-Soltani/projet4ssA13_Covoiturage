package tn.esprit.reclamation.messaging;

public record DriverComplaintAcceptedEvent(String eventId, Long reclamationId, Long conducteurId) {}
