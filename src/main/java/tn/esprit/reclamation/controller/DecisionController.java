
package tn.esprit.reclamation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.esprit.reclamation.entity.Decision;
import tn.esprit.reclamation.service.DecisionService;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DecisionController {

    private final DecisionService service;

    @PostMapping("/reclamations/{id}/decision")
    @ResponseStatus(HttpStatus.CREATED)
    public Decision create(
            @PathVariable Long id,
            @Valid @RequestBody Decision d) {
        return service.create(id, d);
    }

    @GetMapping("/reclamations/{id}/decision")
    public Decision parReclamation(@PathVariable Long id) {
        return service.findByReclamation(id);
    }

    @GetMapping("/decisions")
    public List<Decision> findAll() {
        return service.findAll();
    }

    @GetMapping("/decisions/{id}")
    public Decision findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/decisions/{id}")
    public Decision update(
            @PathVariable Long id,
            @Valid @RequestBody Decision d) {
        return service.update(id, d);
    }

    @DeleteMapping("/decisions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
