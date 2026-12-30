
package tn.esprit.reclamation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.entity.Decision;
import tn.esprit.reclamation.dto.DossierDto;
import tn.esprit.reclamation.service.TrajetReclamationService;
import tn.esprit.reclamation.service.RemboursementService;

@RestController
@RequestMapping("/api/reclamations")
@RequiredArgsConstructor
public class AvanceController {

    private final TrajetReclamationService trajets;
    private final RemboursementService remboursements;

    // Création d'une réclamation vérifiée
    @PostMapping("/verifiee")
    @ResponseStatus(HttpStatus.CREATED)
    public Reclamation creer(@Valid @RequestBody Reclamation r) {
        return trajets.creer(r);
    }

    // Consultation du dossier complet
    @GetMapping("/{id}/dossier")
    public DossierDto dossier(@PathVariable Long id) {
        return trajets.dossier(id);
    }

    // Demande de remboursement
    @PostMapping("/{id}/remboursement")
    public Decision rembourser(
            @PathVariable Long id,
            @RequestParam BigDecimal montant) {

        return remboursements.demander(id, montant);
    }
}
