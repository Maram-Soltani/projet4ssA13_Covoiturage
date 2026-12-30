package tn.esprit.reclamation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.reclamation.dto.ReservationDto;

@FeignClient(name = "${services.reservation:reservation-service}")
public interface ReservationClient {

    @GetMapping("/api/reservations/{id}")
    ReservationDto getReservation(@PathVariable("id") Long id);
}