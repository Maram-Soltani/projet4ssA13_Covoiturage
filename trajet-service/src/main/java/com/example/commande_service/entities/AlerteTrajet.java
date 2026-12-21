package com.example.commande_service.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor

public class AlerteTrajet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long utilisateurId;
    private String villeDepart;
    private String villeArrivee;
    private LocalDate dateSouhaitee;
    private boolean active = true;

    /** Dependance vers Trajet : l'alerte "surveille" les trajets. */
    public boolean correspond(Trajet t) {
        return active
                && t.getStatut() == StatutTrajet.PLANIFIE
                && villeDepart.equalsIgnoreCase(t.getVilleDepart())
                && villeArrivee.equalsIgnoreCase(t.getVilleArrivee())
                && t.getDateDepart() != null
                && dateSouhaitee.equals(t.getDateDepart().toLocalDate());
    }
}
