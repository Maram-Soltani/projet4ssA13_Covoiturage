package com.example.commande_service.controllers;

import lombok.RequiredArgsConstructor;
import com.example.commande_service.entities.Trajet;
import com.example.commande_service.entities.TrajetRecurrent;
import com.example.commande_service.services.TrajetRecurrentService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/trajets-recurrents")
@RequiredArgsConstructor
public class TrajetRecurrentController {

    private final TrajetRecurrentService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TrajetRecurrent ajouter(@RequestBody TrajetRecurrent r) { return service.ajouter(r); }

    @GetMapping
    public List<TrajetRecurrent> lister() { return service.lister(); }

    @GetMapping("/{id}")
    public TrajetRecurrent consulter(@PathVariable Long id) { return service.consulter(id); }

    @PutMapping("/{id}")
    public TrajetRecurrent modifier(@PathVariable Long id, @RequestBody TrajetRecurrent r) { return service.modifier(id, r); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.supprimer(id); }

    @PostMapping("/{id}/generer")
    public List<Trajet> generer(@PathVariable Long id) { return service.generer(id); }
}
