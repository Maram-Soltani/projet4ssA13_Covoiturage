
package tn.esprit.reclamation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.reclamation.dto.UtilisateurDto;

@FeignClient(
        name = "USER-SERVICE",
        url = "${services.utilisateur-url:http://100.108.134.18:8090}"
)
public interface UtilisateurClient {

    @GetMapping("/users/{id}")
    UtilisateurDto getUser(@PathVariable("id") Long id);
}
