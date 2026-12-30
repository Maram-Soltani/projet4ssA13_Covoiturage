package com.covoiturage.paiement.controller;

import com.covoiturage.paiement.dto.RechargeRequest;
import com.covoiturage.paiement.entity.*;
import com.covoiturage.paiement.service.PortefeuilleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/portefeuilles")
@RequiredArgsConstructor
public class PortefeuilleController {

    private final PortefeuilleService service;

    @GetMapping("/{utilisateurId}")
    public Portefeuille consulter(@PathVariable Long utilisateurId) {
        return service.consulter(utilisateurId);
    }

    // création explicite (en prod : déclenchée par l'événement UtilisateurInscrit)
    @PostMapping("/{utilisateurId}")
    public ResponseEntity<Portefeuille> creer(@PathVariable Long utilisateurId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.getOuCreer(utilisateurId));
    }

    @PostMapping("/{utilisateurId}/recharges")
    public ResponseEntity<Transaction> recharger(@PathVariable Long utilisateurId,
                                                 @Valid @RequestBody RechargeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.recharger(utilisateurId, req.montant()));
    }

    @GetMapping("/{utilisateurId}/transactions")
    public List<Transaction> historique(@PathVariable Long utilisateurId) {
        return service.historique(utilisateurId);
    }
}
