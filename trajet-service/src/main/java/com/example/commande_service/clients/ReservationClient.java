package com.example.commande_service.clients;

import com.example.commande_service.dto.AnnulationRequest;
import com.example.commande_service.dto.ReservationDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestBody;


import java.util.List;

@FeignClient(name = "reservation-service",
        fallbackFactory = ReservationFallback.class)
public interface ReservationClient {
    @GetMapping("/api/reservations/trajet/{trajetId}")
    List<ReservationDto> parTrajet(@PathVariable("trajetId") Long trajetId);
    @PostMapping("/api/reservations/{id}/annuler")
    void annulerParTrajet(
            @PathVariable("id") Long id,
            @RequestBody AnnulationRequest request
    );


}