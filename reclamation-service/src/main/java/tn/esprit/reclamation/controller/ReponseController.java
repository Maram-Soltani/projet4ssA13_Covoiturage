
package tn.esprit.reclamation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.reclamation.entity.Reponse;
import tn.esprit.reclamation.service.ReponseService;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReponseController {

    private final ReponseService service;

    // CREATE
    @PostMapping("/reclamations/{reclamationId}/reponses")
    @ResponseStatus(HttpStatus.CREATED)
    public Reponse create(
            @PathVariable Long reclamationId,
            @Valid @RequestBody Reponse rep) {

        return service.create(reclamationId, rep);
    }

    // READ BY RECLAMATION
    @GetMapping("/reclamations/{reclamationId}/reponses")
    public List<Reponse> findByReclamation(
            @PathVariable Long reclamationId) {

        return service.findByReclamation(reclamationId);
    }

    // READ ALL
    @GetMapping("/reponses")
    public List<Reponse> findAll() {
        return service.findAll();
    }

    // READ BY ID
    @GetMapping("/reponses/{id}")
    public Reponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    // UPDATE
    @PutMapping("/reponses/{id}")
    public Reponse update(
            @PathVariable Long id,
            @Valid @RequestBody Reponse data) {

        return service.update(id, data);
    }

    // DELETE
    @DeleteMapping("/reponses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
