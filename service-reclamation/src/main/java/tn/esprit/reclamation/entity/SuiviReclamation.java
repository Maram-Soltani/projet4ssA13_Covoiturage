package tn.esprit.reclamation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;
import tn.esprit.reclamation.enums.StatutReclamation;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class SuiviReclamation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idSuivi;
    @Enumerated(EnumType.STRING)
    private StatutReclamation ancienStatut;
    @Enumerated(EnumType.STRING)
    private StatutReclamation nouveauStatut;
    @Column(length = 2000)
    private String commentaire;
    private LocalDateTime dateSuivi;
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "reclamation_id")
    private Reclamation reclamation;
}
