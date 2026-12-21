package com.example.commande_service.controllers;

import lombok.RequiredArgsConstructor;
import com.example.commande_service.entities.AlerteTrajet;
import com.example.commande_service.entities.Trajet;
import com.example.commande_service.services.AlerteTrajetService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/alertes")
@RequiredArgsConstructor
public class AlerteTrajetController {

    private final AlerteTrajetService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlerteTrajet ajouter(@RequestBody AlerteTrajet a) { return service.ajouter(a); }

    @GetMapping
    public List<AlerteTrajet> lister() { return service.lister(); }

    @GetMapping("/{id}")
    public AlerteTrajet consulter(@PathVariable Long id) { return service.consulter(id); }

    @PutMapping("/{id}")
    public AlerteTrajet modifier(@PathVariable Long id, @RequestBody AlerteTrajet a) { return service.modifier(id, a); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) { service.supprimer(id); }

    @GetMapping("/{id}/trajets")
    public List<Trajet> trajetsCorrespondants(@PathVariable Long id) { return service.trajetsCorrespondants(id); }
}
