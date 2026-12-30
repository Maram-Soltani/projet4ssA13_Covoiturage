
package tn.esprit.reclamation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.reclamation.entity.Reclamation;
import tn.esprit.reclamation.entity.SuiviReclamation;
import tn.esprit.reclamation.enums.StatutReclamation;
import tn.esprit.reclamation.enums.TypeReclamation;
import tn.esprit.reclamation.service.ReclamationService;

import java.util.List;

@RestController
@RequestMapping("/api/reclamations")
@RequiredArgsConstructor
public class ReclamationController {

    private final ReclamationService service;

    // CREATE GENERAL
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Reclamation create(@Valid @RequestBody Reclamation r) {
        return service.create(r);
    }

    // F4 : RECLAMATION PAIEMENT
    @PostMapping("/paiement")
    @ResponseStatus(HttpStatus.CREATED)
    public Reclamation createPaiement(@Valid @RequestBody Reclamation r) {

        if (r.getType() != TypeReclamation.PROBLEME_PAIEMENT) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le type doit etre PROBLEME_PAIEMENT"
            );
        }

        return service.create(r);
    }

    // READ ALL
    @GetMapping
    public List<Reclamation> findAll(
            @RequestParam(required = false) StatutReclamation statut,
            @RequestParam(required = false) Long utilisateurId) {

        if (statut != null) {
            return service.findByStatut(statut);
        }

        if (utilisateurId != null) {
            return service.findByUtilisateur(utilisateurId);
        }

        return service.findAll();
    }

    // READ BY ID
    @GetMapping("/{id}")
    public Reclamation findById(@PathVariable Long id) {
        return service.findById(id);
    }

    // UPDATE
    @PutMapping("/{id}")
    public Reclamation update(
            @PathVariable Long id,
            @Valid @RequestBody Reclamation data) {

        return service.update(id, data);
    }

    // CHANGE STATUS
    @PatchMapping("/{id}/statut")
    public Reclamation changerStatut(
            @PathVariable Long id,
            @RequestParam StatutReclamation statut,
            @RequestParam(required = false) String commentaire) {

        if (statut == StatutReclamation.RESOLUE) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Utilisez /accepter, /rejeter ou une decision"
            );
        }

        return service.changerStatut(id, statut, commentaire);
    }

    // HISTORY
    @GetMapping("/{id}/suivis")
    public List<SuiviReclamation> suivis(@PathVariable Long id) {
        return service.suivis(id);
    }

    // DELETE
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
