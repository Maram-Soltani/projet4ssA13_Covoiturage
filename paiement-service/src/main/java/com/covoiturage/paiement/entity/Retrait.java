package com.covoiturage.paiement.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor
public class Retrait {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private BigDecimal montant;
    private String rib;

    @Enumerated(EnumType.STRING)
    private StatutRetrait statut = StatutRetrait.EN_ATTENTE;

    private LocalDateTime dateDemande = LocalDateTime.now();
    private LocalDateTime dateTraitement;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portefeuille_id")
    private Portefeuille portefeuille;
}
