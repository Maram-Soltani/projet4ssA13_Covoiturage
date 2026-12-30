package tn.esprit.reclamation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import tn.esprit.reclamation.enums.ResultatDecision;

import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Decision {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idDecision;

    private String description;

    @NotNull
    @Enumerated(EnumType.STRING)
    private ResultatDecision resultat;

    private LocalDateTime dateDecision;

    // FK logique
    private Long responsableId;

    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    private java.math.BigDecimal montantRembourse;

    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    private String statutRemboursement;

    @JsonIgnore
    @OneToOne
    @JoinColumn(name = "reclamation_id", unique = true)
    private Reclamation reclamation;

    public Long getReclamationId() {
        return reclamation != null ? reclamation.getIdReclamation() : null;
    }
}
