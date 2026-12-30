
package tn.esprit.reclamation.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import tn.esprit.reclamation.client.TrajetClient;
import tn.esprit.reclamation.client.UtilisateurClient;
import tn.esprit.reclamation.dto.TrajetDto;

@RestController
@RequestMapping("/api/test")
@RequiredArgsConstructor
public class CommunicationTestController {

    private final TrajetClient trajetClient;
    private final UtilisateurClient utilisateurClient;

    @GetMapping("/trajet/{id}")
    public TrajetDto testTrajet(@PathVariable Long id) {
        return trajetClient.getTrajet(id);
    }

    @GetMapping("/user/{id}")
    public Object testUser(@PathVariable Long id) {
        return utilisateurClient.getUser(id);
    }
}
