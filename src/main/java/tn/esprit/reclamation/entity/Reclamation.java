
package tn.esprit.reclamation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import tn.esprit.reclamation.enums.StatutReclamation;
import tn.esprit.reclamation.enums.TypeReclamation;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Reclamation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idReclamation;

    @NotBlank
    private String titre;

    @Column(length = 2000)
    private String description;

    private LocalDateTime dateCreation;

    @Enumerated(EnumType.STRING)
    private StatutReclamation statut;

    @NotNull
    @Enumerated(EnumType.STRING)
    private TypeReclamation type;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean acceptee;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Boolean prioritaire;

    @NotNull
    @com.fasterxml.jackson.annotation.JsonAlias("passagerId")
    private Long utilisateurId;

    private Long conducteurId;

    private Long trajetId;

    private Long reservationId;

    @JsonIgnore
    @OneToMany(mappedBy = "reclamation",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    private List<Reponse> reponses = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "reclamation",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    private List<SuiviReclamation> suivis = new ArrayList<>();

    @JsonIgnore
    @OneToOne(mappedBy = "reclamation",
            cascade = CascadeType.ALL,
            orphanRemoval = true)
    private Decision decision;
}
