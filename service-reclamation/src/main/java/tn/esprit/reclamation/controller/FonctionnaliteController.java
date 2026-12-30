
package tn.esprit.reclamation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.enums.TypeReclamation;
import tn.esprit.reclamation.service.ReclamationService;

@RestController
@RequestMapping("/api/reclamations")
@RequiredArgsConstructor
public class FonctionnaliteController {

    private final ReclamationService service;

    // F1 : Réclamation contre un conducteur
    @PostMapping("/conducteur")
    @ResponseStatus(HttpStatus.CREATED)
    public Reclamation contreConducteur(
            @Valid @RequestBody Reclamation r) {

        exiger(r.getConducteurId(), "conducteurId");

        return service.create(r);
    }

    // F2 : Réclamation concernant un trajet
    @PostMapping("/trajet")
    @ResponseStatus(HttpStatus.CREATED)
    public Reclamation surTrajet(
            @Valid @RequestBody Reclamation r) {

        exiger(r.getTrajetId(), "trajetId");
        exiger(r.getConducteurId(), "conducteurId");

        return service.create(r);
    }

    // F3 : Réclamation concernant une réservation
    @PostMapping("/reservation")
    @ResponseStatus(HttpStatus.CREATED)
    public Reclamation surReservation(
            @Valid @RequestBody Reclamation r) {

        exiger(r.getReservationId(), "reservationId");
        exiger(r.getTrajetId(), "trajetId");

        return service.create(r);
    }

    // F4 : Réclamation concernant un paiement
    @PostMapping("/paiement")
    @ResponseStatus(HttpStatus.CREATED)
    public Reclamation surPaiement(
            @Valid @RequestBody Reclamation r) {

        exiger(r.getReservationId(), "reservationId");

        r.setType(TypeReclamation.PROBLEME_PAIEMENT);

        return service.create(r);
    }

    // F6 : Accepter une réclamation
    @PostMapping("/{id:\\d+}/accepter")
    public Reclamation accepter(
            @PathVariable("id") Long id,
            @RequestParam(required = false) String commentaire) {

        exiger(id, "id");

        return service.decider(id, true, commentaire);
    }

    // F6 : Rejeter une réclamation
    @PostMapping("/{id:\\d+}/rejeter")
    public Reclamation rejeter(
            @PathVariable("id") Long id,
            @RequestParam(required = false) String commentaire) {

        exiger(id, "id");

        return service.decider(id, false, commentaire);
    }

    // Vérification des champs obligatoires
    private void exiger(Long valeur, String nom) {

        if (valeur == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    nom + " obligatoire"
            );
        }
    }
}
