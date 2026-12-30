package tn.esprit.reclamation.dto;

import com.fasterxml.jackson.annotation.JsonAlias;

public record UtilisateurDto(
        Long id,
        String nom,
        String role,
        @JsonAlias({"statut", "status", "etatCompte", "actif", "active", "enabled"})
        String etat
) {}
