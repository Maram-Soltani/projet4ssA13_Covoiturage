package org.example.reservation.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Annulation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long annuleePar;

    private String motif;

    private LocalDateTime date = LocalDateTime.now();

    private int pourcentageRemboursement;     // 0 à 100


    private BigDecimal montantRembourse;
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id")
    @JsonIgnore
    private Reservation reservation;

    public BigDecimal calculerRemboursement() {
        return reservation.getMontantTotal()
                .multiply(BigDecimal.valueOf(pourcengageSafe()))
                .divide(BigDecimal.valueOf(100));
    }

    private int pourcengageSafe() {
        return Math.max(0, Math.min(100, pourcentageRemboursement));
    }
}