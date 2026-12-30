package tn.esprit.reclamation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Reponse {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idReponse;
    @NotBlank
    @Column(length = 2000)
    private String contenu;
    private LocalDateTime dateReponse;
    private Long auteurId;
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "reclamation_id")
    private Reclamation reclamation;
}
