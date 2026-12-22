package com.covoiturage.paiement.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.math.BigDecimal;

@FeignClient(name = "reservation-service")
public interface ReservationClient {

    @GetMapping("/api/reservations/{id}")
    ReservationDto consulter(@PathVariable("id") Long id);

    @GetMapping("/api/reservations/trajet/{trajetId}")
    java.util.List<ReservationDto> parTrajet(@PathVariable("trajetId") Long trajetId);

    record ReservationDto(Long id, Long trajetId, Long passagerId, BigDecimal montantTotal, String statut) { }
}
