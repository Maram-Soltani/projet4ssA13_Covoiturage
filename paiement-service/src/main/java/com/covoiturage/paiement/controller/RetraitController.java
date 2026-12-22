package com.covoiturage.paiement.controller;

import com.covoiturage.paiement.dto.*;
import com.covoiturage.paiement.entity.Retrait;
import com.covoiturage.paiement.service.RetraitService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/retraits")
@RequiredArgsConstructor
public class RetraitController {

    private final RetraitService service;

    @PostMapping
    public ResponseEntity<Retrait> demander(@Valid @RequestBody RetraitRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.demander(req.conducteurId(), req.montant(), req.rib()));
    }

    @GetMapping
    public List<Retrait> lister() { return service.lister(); }

    @GetMapping("/{id}")
    public Retrait consulter(@PathVariable Long id) { return service.consulter(id); }

    @PatchMapping("/{id}/traitement")
    public Retrait traiter(@PathVariable Long id, @Valid @RequestBody TraitementRequest req) {
        return service.traiter(id, req.statut());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id) {
        service.supprimer(id);
        return ResponseEntity.noContent().build();
    }
}
