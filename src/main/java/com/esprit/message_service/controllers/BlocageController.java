package com.esprit.message_service.controllers;

import com.esprit.message_service.clients.UtilisateurGateway;
import com.esprit.message_service.entities.Blocage;
import com.esprit.message_service.repositories.BlocageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/blocages") @RequiredArgsConstructor
public class BlocageController {
    private final BlocageRepository blocages;
    private final UtilisateurGateway utilisateurs;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Blocage block(@RequestBody Blocage body) {
        String from = body.getBloqueurId(), to = body.getBloqueId();
        if (from == null || from.isBlank() || to == null || to.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "bloqueurId et bloqueId sont obligatoires");
        if (from.equals(to))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de se bloquer soi-meme");
        utilisateurs.requireUser(to);
        if (blocages.existsByBloqueurIdAndBloqueId(from, to))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Utilisateur deja bloque");
        Blocage b = new Blocage();
        b.setBloqueurId(from);
        b.setBloqueId(to);
        return blocages.save(b);
    }

    /** Liste des personnes que {bloqueurId} a bloquées. */
    @GetMapping
    public List<Blocage> list(@RequestParam String bloqueurId) {
        return blocages.findByBloqueurId(bloqueurId);
    }

    /** Débloquer : DELETE /api/blocages?bloqueurId=1&bloqueId=2 */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unblock(@RequestParam String bloqueurId, @RequestParam String bloqueId) {
        Blocage b = blocages.findByBloqueurIdAndBloqueId(bloqueurId, bloqueId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Blocage introuvable"));
        blocages.delete(b);
    }
}
