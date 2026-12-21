package com.example.commande_service.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Getter
@Setter
@NoArgsConstructor

public class TrajetRecurrent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long conducteurId;
    private String villeDepart;
    private String villeArrivee;
    private LocalTime heure;

    @ElementCollection(fetch = FetchType.EAGER)
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> jours = new HashSet<>();

    private LocalDate dateFin;

    @OneToMany(mappedBy = "trajetRecurrent")
    @JsonIgnore
    private List<Trajet> trajets = new ArrayList<>();

    /** Genere un trajet pour chaque jour correspondant, d'aujourd'hui jusqu'a dateFin. */
    public List<Trajet> genererTrajets() {
        List<Trajet> resultat = new ArrayList<>();
        for (LocalDate d = LocalDate.now(); !d.isAfter(dateFin); d = d.plusDays(1)) {
            if (jours.contains(d.getDayOfWeek())) {
                Trajet t = new Trajet();
                t.setConducteurId(conducteurId);
                t.setVilleDepart(villeDepart);
                t.setVilleArrivee(villeArrivee);
                t.setDateDepart(d.atTime(heure));
                t.setPrixParPlace(BigDecimal.ZERO);
                t.setPlacesTotal(4);
                t.setPlacesRestantes(4);
                t.setStatut(StatutTrajet.PLANIFIE);
                t.setTrajetRecurrent(this);
                resultat.add(t);
            }
        }
        return resultat;
    }
}
