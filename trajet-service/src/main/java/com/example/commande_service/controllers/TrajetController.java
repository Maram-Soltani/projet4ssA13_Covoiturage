package com.example.commande_service.controllers;

import lombok.RequiredArgsConstructor;
import com.example.commande_service.entities.Trajet;
import com.example.commande_service.services.TrajetService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/trajets", "/api/trajets"})
@RequiredArgsConstructor
public class TrajetController {

    private final TrajetService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Trajet ajouter(@RequestBody Trajet trajet) { return service.ajouter(trajet); }

    @GetMapping
    public List<Trajet> lister() { return service.lister(); }

    @GetMapping("/{id}")
    public Trajet consulter(@PathVariable Long id) { return service.consulter(id); }

    @PutMapping("/{id}")
    public Trajet modifier(@PathVariable Long id, @RequestBody Trajet trajet) { return service.modifier(id, trajet); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.supprimer(id); }

    @PutMapping("/{id}/publier")
    public Trajet publier(@PathVariable Long id) { return service.publier(id); }

    @PutMapping("/{id}/reserver")
    public Trajet reserver(@PathVariable Long id, @RequestParam int places) { return service.reserver(id, places); }

    @PutMapping("/{id}/liberer")
    public Trajet liberer(@PathVariable Long id, @RequestParam int places) { return service.liberer(id, places); }

    @PutMapping("/{id}/demarrer")
    public Trajet demarrer(@PathVariable Long id) { return service.demarrer(id); }

    @PutMapping("/{id}/terminer")
    public Trajet terminer(@PathVariable Long id) { return service.terminer(id); }

    @PutMapping("/{id}/annuler")
    public Trajet annuler(@PathVariable Long id) { return service.annuler(id); }
    @PostMapping("/{id}/retard")
    public Trajet signalerRetard(@PathVariable Long id, @RequestParam int minutes) {
        return service.signalerRetard(id, minutes);
    }
}
