package com.esprit.message_service.controllers;

import com.esprit.message_service.clients.ReservationGateway;
import com.esprit.message_service.clients.TrajetGateway;
import com.esprit.message_service.entities.Position;
import com.esprit.message_service.repositories.PositionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/positions") @RequiredArgsConstructor
public class PositionController {
    private final PositionRepository positions;
    private final TrajetGateway trajets;
    private final ReservationGateway reservations;

    @PostMapping
    public Position share(@RequestBody Position body) {
        Long trajetId = body.getTrajetId();
        String userId = body.getUtilisateurId();
        Double lat = body.getLatitude(), lng = body.getLongitude();
        if (trajetId == null || userId == null || lat == null || lng == null
                || Math.abs(lat) > 90 || Math.abs(lng) > 180)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Position invalide");

        checkAccess(trajetId, userId);

        // one position per person per trip: update it instead of piling them up
        Position p = positions.findFirstByTrajetIdAndUtilisateurId(trajetId, userId).orElseGet(Position::new);
        p.setTrajetId(trajetId);
        p.setUtilisateurId(userId);
        p.setLatitude(lat);
        p.setLongitude(lng);
        p.setExpireAt(LocalDateTime.now().plusMinutes(5));
        return positions.save(p);
    }

    @GetMapping("/trajet/{trajetId}")
    public List<Position> view(@PathVariable Long trajetId, @RequestParam String utilisateurId) {
        checkAccess(trajetId, utilisateurId);
        return positions.findByTrajetIdAndExpireAtAfter(trajetId, LocalDateTime.now());
    }

    private void checkAccess(Long trajetId, String userId) {
        var trajet = trajets.requireTrajet(trajetId);
        if (!"EN_COURS".equals(trajet.statut()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Le trajet n'est pas en cours");
        if (!String.valueOf(trajet.conducteurId()).equals(userId)
                && !reservations.isConfirmedPassenger(trajetId, userId))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vous ne faites pas partie de ce trajet");
    }
}