package com.covoiturage.paiement.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor
public class Portefeuille {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // id du service Utilisateur : simple Long, pas de clé étrangère (base par microservice)
    @Column(nullable = false, unique = true)
    private Long utilisateurId;

    @Column(nullable = false)
    private BigDecimal solde = BigDecimal.ZERO;

    @Column(nullable = false)
    private BigDecimal montantBloque = BigDecimal.ZERO;

    private LocalDateTime dateCreation = LocalDateTime.now();

    @JsonIgnore
    @OneToMany(mappedBy = "portefeuille", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Transaction> transactions = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "portefeuille", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Retrait> retraits = new ArrayList<>();
}
