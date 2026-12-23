package com.esprit.message_service.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "trajet-service")
public interface TrajetClient {
    @GetMapping("/trajets/{id}")
    TrajetDto get(@PathVariable("id") Long id);

    record TrajetDto(Long id, Long conducteurId, String statut) {}
}