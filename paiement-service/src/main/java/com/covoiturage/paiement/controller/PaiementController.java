package com.covoiturage.paiement.controller;

import com.covoiturage.paiement.dto.BlocageRequest;
import com.covoiturage.paiement.entity.Transaction;
import com.covoiturage.paiement.service.PortefeuilleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/paiements")
@RequiredArgsConstructor
public class PaiementController {

    private final PortefeuilleService service;

    // appelé par le microservice Réservation
    @PostMapping("/blocage")
    public ResponseEntity<Transaction> bloquer(@Valid @RequestBody BlocageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.bloquer(req.reservationId(), req.passagerId(), req.montant()));
    }
}
