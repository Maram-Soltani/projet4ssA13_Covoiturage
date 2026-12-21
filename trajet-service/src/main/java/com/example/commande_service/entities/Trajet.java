package com.example.commande_service.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor

public class Trajet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long conducteurId;
    private Long vehiculeId;
    private String villeDepart;
    private String villeArrivee;
    private double latDepart;
    private double lngDepart;
    private double latArrivee;
    private double lngArrivee;
    private LocalDateTime dateDepart;
    private BigDecimal prixParPlace;
    private int placesTotal;
    private int placesRestantes;

    @Enumerated(EnumType.STRING)
    private StatutTrajet statut = StatutTrajet.PLANIFIE;

    // Composition : un trajet "passe par" 0..* etapes
    @OneToMany(mappedBy = "trajet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordre ASC")
    private List<EtapeTrajet> etapes = new ArrayList<>();

    // Un trajet recurrent "genere" 0..* trajets
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "trajet_recurrent_id")
    @JsonIgnore
    private TrajetRecurrent trajetRecurrent;

    public void publier() {
        this.statut = StatutTrajet.PLANIFIE;
    }

    public void reserverPlaces(int n) {
        if (n <= 0) {
            throw new IllegalStateException("Le nombre de places doit etre positif");
        }
        if (statut != StatutTrajet.PLANIFIE) {
            throw new IllegalStateException("Reservation impossible : trajet " + statut);
        }
        if (n > placesRestantes) {
            throw new IllegalStateException("Places insuffisantes : " + placesRestantes + " restante(s)");
        }
        this.placesRestantes -= n;
    }

    public void libererPlaces(int n) {
        if (n <= 0 || placesRestantes + n > placesTotal) {
            throw new IllegalStateException("Nombre de places a liberer invalide");
        }
        this.placesRestantes += n;
    }

    public void demarrer() {
        if (statut != StatutTrajet.PLANIFIE) {
            throw new IllegalStateException("Seul un trajet PLANIFIE peut demarrer");
        }
        this.statut = StatutTrajet.EN_COURS;
    }

    public void terminer() {
        if (statut != StatutTrajet.EN_COURS) {
            throw new IllegalStateException("Seul un trajet EN_COURS peut etre termine");
        }
        this.statut = StatutTrajet.TERMINE;
    }

    public void annuler() {
        if (statut == StatutTrajet.TERMINE) {
            throw new IllegalStateException("Un trajet termine ne peut pas etre annule");
        }
        this.statut = StatutTrajet.ANNULE;
    }
}
