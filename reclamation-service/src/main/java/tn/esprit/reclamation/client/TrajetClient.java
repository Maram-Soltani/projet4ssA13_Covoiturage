package tn.esprit.reclamation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.reclamation.dto.TrajetDto;

@FeignClient(name = "${services.trajet:TRAJET-SERVICE}")
public interface TrajetClient {

    @GetMapping("/trajets/{id}")
    TrajetDto getTrajet(@PathVariable("id") Long id);
}