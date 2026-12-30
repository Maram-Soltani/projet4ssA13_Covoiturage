package org.example.reservation.clients;

import org.example.reservation.dto.BlocageRequest;
//import org.example.reservation.dto.RemboursementRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "PAIEMENT-SERVICE")
public interface PaiementClient {

    @PostMapping("/api/v1/paiements/blocage")
    Object bloquer(@RequestBody BlocageRequest request);

    @PostMapping("/api/v1/paiements/{reservationId}/rembourser")
    void rembourser(@PathVariable("reservationId") Long reservationId);
}