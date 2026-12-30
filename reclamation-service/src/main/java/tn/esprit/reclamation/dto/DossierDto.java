package tn.esprit.reclamation.dto;

public record DossierDto(Long reclamationId, UtilisateurDto passager, ReservationDto reservation,
                         TrajetDto trajet, PaiementDto paiement,
                         int score, String priorite, String suggestion) {}
