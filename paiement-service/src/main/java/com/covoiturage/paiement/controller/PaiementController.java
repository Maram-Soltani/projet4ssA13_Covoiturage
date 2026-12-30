package com.covoiturage.paiement.controller;

import com.covoiturage.paiement.dto.BlocageRequest;
import com.covoiturage.paiement.entity.Transaction;
import com.covoiturage.paiement.service.PortefeuilleService;
import jakarta.validation.Valid;
import com.covoiturage.paiement.messaging.PaiementPublisher;
import lombok.RequiredArgsConstructor;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/paiements")
@RequiredArgsConstructor
public class PaiementController {

    private final PortefeuilleService service;
    private final PaiementPublisher publisher;

    // appelé par le microservice Réservation
    @PostMapping("/blocage")
    public ResponseEntity<Transaction> bloquer(@Valid @RequestBody BlocageRequest req) {
        Transaction t = service.bloquer(req.reservationId(), req.passagerId(), req.montant());
        // Async 1
        publisher.publier("paiement.bloque", Map.of("reservationId", req.reservationId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(t);
    }

    @PostMapping("/{reservationId}/rembourser")
    public Transaction rembourser(@PathVariable Long reservationId) {
        Transaction t = service.rembourser(reservationId);
        // Async 2
        publisher.publier("paiement.rembourse", Map.of("reservationId", reservationId));
        return t;
    }

    @PostMapping("/{reservationId}/regler")
    public Transaction regler(@PathVariable Long reservationId) {
        return service.regler(reservationId);
    }
}
