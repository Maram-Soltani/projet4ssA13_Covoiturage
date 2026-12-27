package org.example.reservation.controllers;

import lombok.AllArgsConstructor;
import org.example.reservation.dto.AnnulationRequest;
import org.example.reservation.dto.ReclamationRequest;
import org.example.reservation.dto.ReservationRequest;
import org.example.reservation.entities.Reservation;
import org.example.reservation.services.IReservationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/api/reservations")
@AllArgsConstructor
public class ReservationController {

    private final IReservationService reservationService;

    @PostMapping
    public ResponseEntity<Reservation> ajouterReservation(@RequestBody ReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.ajouterReservation(request));
    }

    @GetMapping
    public List<Reservation> consulterReservations() {
        return reservationService.consulterReservations();
    }

    @GetMapping("/{id}")
    public Reservation consulterReservationById(@PathVariable long id) {
        return reservationService.consulterReservationById(id);
    }

    @GetMapping("/passager/{passagerId}")
    public List<Reservation> consulterParPassager(@PathVariable long passagerId) {
        return reservationService.consulterReservationsByPassager(passagerId);
    }

    @GetMapping("/trajet/{trajetId}")
    public List<Reservation> consulterParTrajet(@PathVariable long trajetId) {
        return reservationService.consulterReservationsByTrajet(trajetId);
    }

    @PutMapping("/{id}")
    public Reservation modifierReservation(@PathVariable long id, @RequestBody ReservationRequest request) {
        return reservationService.modifierReservation(id, request);
    }

    @PatchMapping("/{id}/confirmer")
    public Reservation confirmer(@PathVariable long id, @RequestParam long acteurId) {
        return reservationService.confirmerReservation(id, acteurId);
    }

    @PatchMapping("/{id}/refuser")
    public Reservation refuser(@PathVariable long id, @RequestParam long acteurId) {
        return reservationService.refuserReservation(id, acteurId);
    }

    @PatchMapping("/{id}/terminer")
    public Reservation terminer(@PathVariable long id, @RequestParam long acteurId) {
        return reservationService.terminerReservation(id, acteurId);
    }

    @PostMapping("/{id}/annuler")
    public Reservation annuler(@PathVariable long id, @RequestBody AnnulationRequest request) {
        return reservationService.annulerReservation(id, request);
    }

    @PostMapping("/{id}/reclamation")
    public ResponseEntity<Void> reclamer(@PathVariable long id, @RequestBody ReclamationRequest request) {
        reservationService.signalerReclamation(id, request);
        return ResponseEntity.accepted().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimerReservationById(@PathVariable long id) {
        reservationService.supprimerReservationById(id);
        return ResponseEntity.noContent().build();
    }
}