package com.esprit.message_service.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

@FeignClient(name = "reservation-service")
public interface ReservationClient {
    @GetMapping("/api/reservations/trajet/{trajetId}")
    List<ReservationDto> byTrajet(@PathVariable("trajetId") Long trajetId);

    record ReservationDto(Long passagerId, String statut) {}
}