package org.example.reservation.entities;
import org.example.reservation.entities.enums.StatutReservation;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Références vers les autres microservices : juste des IDs, pas de @ManyToOne
    private Long trajetId;
    private Long passagerId;

    private int nbPlaces;

    @Column(precision = 10, scale = 2)
    private BigDecimal prixUnitaire;

    @Column(precision = 10, scale = 2)
    private BigDecimal montantTotal;

    @Enumerated(EnumType.STRING)
    private StatutReservation statut;

    private LocalDateTime dateCreation;

    // 1 réservation -> 1..* lignes d'historique
    @OneToMany(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<HistoriqueStatut> historique = new ArrayList<>();

    // 1 réservation -> 0..1 annulation
    @OneToOne(mappedBy = "reservation", cascade = CascadeType.ALL, orphanRemoval = true)
    private Annulation annulation;

    @PrePersist
    void onCreate() {
        dateCreation = LocalDateTime.now();
    }

    public BigDecimal calculerMontant() {
        return prixUnitaire.multiply(BigDecimal.valueOf(nbPlaces));
    }

    // Garde les 2 côtés de l'association synchronisés
    public void ajouterHistorique(HistoriqueStatut h) {
        h.setReservation(this);
        historique.add(h);
    }

    public void setAnnulation(Annulation a) {
        this.annulation = a;
        if (a != null) {
            a.setReservation(this);
        }
    }
}
