package com.covoiturage.paiement.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private TypeTransaction type;

    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    private StatutTransaction statut;

    // id du service Réservation (simple Long)
    private Long reservationId;

    private LocalDateTime date = LocalDateTime.now();

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portefeuille_id")
    private Portefeuille portefeuille;
}
