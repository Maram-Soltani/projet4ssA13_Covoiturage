package com.covoiturage.paiement.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

@FeignClient(name = "trajet-service")
public interface TrajetClient {

    @GetMapping("/trajets/{id}")
    TrajetDto consulter(@PathVariable("id") Long id);

    @GetMapping("/trajets")
    List<TrajetDto> lister();

    record TrajetDto(Long id, Long conducteurId, String statut) { }
}
