
package tn.esprit.reclamation.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.reclamation.entity.SuiviReclamation;
import tn.esprit.reclamation.service.SuiviService;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SuiviController {

    private final SuiviService service;

    // CREATE
    @PostMapping("/reclamations/{reclamationId}/suivis")
    @ResponseStatus(HttpStatus.CREATED)
    public SuiviReclamation create(
            @PathVariable Long reclamationId,
            @RequestBody SuiviReclamation s) {
        return service.create(reclamationId, s);
    }

    // READ ALL
    @GetMapping("/suivis")
    public List<SuiviReclamation> findAll() {
        return service.findAll();
    }

    // READ BY ID
    @GetMapping("/suivis/{id}")
    public SuiviReclamation findById(@PathVariable Long id) {
        return service.findById(id);
    }

    // UPDATE
    @PutMapping("/suivis/{id}")
    public SuiviReclamation update(
            @PathVariable Long id,
            @RequestBody SuiviReclamation data) {
        return service.update(id, data);
    }

    // DELETE
    @DeleteMapping("/suivis/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
