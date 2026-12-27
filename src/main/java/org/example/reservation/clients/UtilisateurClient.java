
package org.example.reservation.clients;

import org.example.reservation.dto.UtilisateurDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service", url = "http://100.108.134.18:8090")
public interface UtilisateurClient {

    @GetMapping("/users/{user_id}")
    UtilisateurDto getUtilisateur(@PathVariable("user_id") Long id);
}
