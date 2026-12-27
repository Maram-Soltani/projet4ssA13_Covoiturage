package org.example.reservation.clients;

import org.example.reservation.dto.TrajetDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "TRAJET-SERVICE", url = "http://100.108.134.18:8086")
public interface TrajetClient {
    @GetMapping("/trajets/{id}")
    TrajetDto getTrajet(@PathVariable("id") Long id);

    @PutMapping("/trajets/{id}/reserver")
    void reserverPlaces(@PathVariable("id") Long id, @RequestParam("places") int places);

    @PutMapping("/trajets/{id}/liberer")
    void libererPlaces(@PathVariable("id") Long id, @RequestParam("places") int places);
}